from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import unquote, urlparse
from fastapi import APIRouter, Depends, File, Form, HTTPException, UploadFile
from fastapi.responses import FileResponse
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession
from app.core.config import settings
from app.core.database import get_db
from app.models.trip import Trip
from app.models.truck import Truck
from app.models.driver import Driver
from app.models.pod import ProofOfDelivery
from app.models.user import User
from app.schemas.pod import VerifyOtpRequest, PodOut
from app.services.auth_service import get_current_user, require_roles
from app.services.authorization import assert_assigned_driver, assert_trip_access
from app.services.pod_service import save_pod_photo, save_signature_svg
from app.services.twilio_verify import check_verification, start_verification
from app.services.websocket_manager import manager

router = APIRouter(prefix="/pod", tags=["Proof of Delivery (POD)"])


async def _get_trip(trip_id: str, db: AsyncSession) -> Trip:
    result = await db.execute(select(Trip).filter(Trip.id == trip_id.strip()))
    trip = result.scalars().first()
    if not trip:
        raise HTTPException(status_code=404, detail=f"Trip '{trip_id}' not found")
    return trip


@router.post("/{trip_id}/request-otp")
async def request_delivery_otp(
    trip_id: str,
    user: User = Depends(require_roles("driver")),
    db: AsyncSession = Depends(get_db),
):
    trip = await _get_trip(trip_id, db)
    assert_assigned_driver(user, trip)
    if not trip.recipient_phone:
        raise HTTPException(status_code=409, detail="No recipient phone is registered for this trip")
    await start_verification(trip.recipient_phone)
    return {"status": "accepted", "message": "Delivery verification code sent to the registered recipient"}


@router.post("/{trip_id}/verify-otp")
async def verify_delivery_otp(
    trip_id: str,
    req: VerifyOtpRequest,
    user: User = Depends(require_roles("driver")),
    db: AsyncSession = Depends(get_db),
):
    trip = await _get_trip(trip_id, db)
    assert_assigned_driver(user, trip)
    if not trip.recipient_phone or not await check_verification(trip.recipient_phone, req.otp):
        raise HTTPException(status_code=400, detail="Invalid or expired OTP code")
    return {
        "status": "success",
        "verified": True,
        "trip_id": trip.id,
        "message": "OTP verified. Complete POD to finalize delivery.",
    }


@router.post("/{trip_id}/complete", response_model=PodOut)
async def complete_proof_of_delivery(
    trip_id: str,
    otp: str = Form(..., min_length=4, max_length=10),
    signature_svg: str = Form(..., description="Recipient signature"),
    recipient_name: str = Form(..., min_length=2, max_length=100),
    recipient_notes: str = Form(""),
    photo: UploadFile = File(..., description="Cargo handover photo"),
    user: User = Depends(require_roles("driver")),
    db: AsyncSession = Depends(get_db),
):
    trip = await _get_trip(trip_id, db)
    assert_assigned_driver(user, trip)
    if trip.status not in {"running", "at_destination"}:
        raise HTTPException(status_code=409, detail="Trip is not ready for delivery confirmation")
    if not trip.recipient_phone or not await check_verification(trip.recipient_phone, otp):
        raise HTTPException(status_code=400, detail="Invalid or expired OTP code")

    photo_url = await save_pod_photo(trip_id, photo)
    saved_sig = save_signature_svg(trip_id, signature_svg)

    now = datetime.now(timezone.utc)
    pod = ProofOfDelivery(
        trip_id=trip.id,
        otp_code="VERIFIED",
        otp_verified_at=now,
        photo_url=photo_url,
        signature_svg=saved_sig,
        recipient_name=recipient_name.strip(),
        recipient_notes=recipient_notes.strip() or None,
        created_at=now,
    )
    db.add(pod)
    trip.status = "delivered"
    trip.delivered_at = now
    trip.distance_done_km = trip.total_distance_km

    t_res = await db.execute(select(Truck).filter(Truck.plate == trip.truck_plate))
    truck = t_res.scalars().first()
    if truck:
        truck.status = "available"

    d_res = await db.execute(select(Driver).filter(Driver.id == trip.driver_id))
    driver = d_res.scalars().first()
    if driver:
        driver.status = "available"
        driver.total_trips_completed += 1

    await db.commit()
    await db.refresh(pod)
    await manager.broadcast_fleet({
        "type": "trip_delivered",
        "trip_id": trip.id,
        "truck_plate": trip.truck_plate,
        "pod_photo_url": photo_url,
    })
    return pod


@router.get("/{trip_id}/media/{filename}")
async def get_pod_media(
    trip_id: str,
    filename: str,
    user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
):
    trip = await _get_trip(trip_id, db)
    assert_trip_access(user, trip)
    result = await db.execute(
        select(ProofOfDelivery).filter(ProofOfDelivery.trip_id == trip.id)
    )
    pod = result.scalars().first()
    if not pod:
        raise HTTPException(status_code=404, detail="POD media not found")

    allowed_names = {
        Path(unquote(urlparse(value).path)).name
        for value in (pod.photo_url, pod.signature_svg)
        if value
    }
    if filename not in allowed_names:
        raise HTTPException(status_code=404, detail="POD media not found")

    root = (Path(settings.UPLOAD_DIR) / "pod").resolve()
    media_path = (root / filename).resolve()
    if media_path.parent != root or not media_path.is_file():
        raise HTTPException(status_code=404, detail="POD media not found")
    return FileResponse(
        media_path,
        media_type="application/octet-stream",
        filename=filename,
    )


@router.get("/{trip_id}", response_model=PodOut)
async def get_pod(
    trip_id: str,
    user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
):
    trip = await _get_trip(trip_id, db)
    assert_trip_access(user, trip)
    result = await db.execute(
        select(ProofOfDelivery).filter(ProofOfDelivery.trip_id == trip.id)
    )
    pod = result.scalars().first()
    if not pod:
        raise HTTPException(
            status_code=404,
            detail=f"Proof of Delivery for trip '{trip_id}' not found",
        )
    return pod
