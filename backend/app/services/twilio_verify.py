import re
from urllib.parse import quote

import httpx
from fastapi import HTTPException, status

from app.core.config import settings


def normalize_phone(phone: str) -> str:
    value = phone.strip()
    if not value.startswith("+"):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail="Phone number must use E.164 format",
        )
    digits = re.sub(r"\D", "", value)
    if not re.fullmatch(r"[1-9]\d{7,14}", digits):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail="Phone number must use E.164 format",
        )
    return f"+{digits}"


def _service_url(action: str) -> str:
    account_sid = settings.TWILIO_ACCOUNT_SID.strip()
    auth_token = settings.TWILIO_AUTH_TOKEN.strip()
    service_sid = settings.TWILIO_VERIFY_SERVICE_SID.strip()
    if not account_sid or not auth_token or not service_sid:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="OTP delivery is not configured",
        )
    return (
        "https://verify.twilio.com/v2/Services/"
        f"{quote(service_sid, safe='')}/{action}"
    )


async def start_verification(phone: str) -> None:
    phone = normalize_phone(phone)
    url = _service_url("Verifications")
    try:
        async with httpx.AsyncClient(timeout=10) as client:
            response = await client.post(
                url,
                auth=(settings.TWILIO_ACCOUNT_SID, settings.TWILIO_AUTH_TOKEN),
                data={"To": phone, "Channel": "sms"},
            )
    except httpx.RequestError as exc:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="OTP provider is unavailable",
        ) from exc
    if response.is_error:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="OTP delivery failed",
        )


async def check_verification(phone: str, code: str) -> bool:
    phone = normalize_phone(phone)
    url = _service_url("VerificationCheck")
    try:
        async with httpx.AsyncClient(timeout=10) as client:
            response = await client.post(
                url,
                auth=(settings.TWILIO_ACCOUNT_SID, settings.TWILIO_AUTH_TOKEN),
                data={"To": phone, "Code": code.strip()},
            )
    except httpx.RequestError as exc:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="OTP provider is unavailable",
        ) from exc
    if response.is_error:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="OTP verification failed",
        )
    try:
        return response.json().get("status") == "approved"
    except ValueError as exc:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="OTP provider returned an invalid response",
        ) from exc
