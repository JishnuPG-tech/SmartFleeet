import atexit
import asyncio
import os
import shutil
import tempfile
from types import SimpleNamespace

os.environ["JWT_SECRET"] = "unit-test-only-secret-that-is-long-enough"
os.environ["DATABASE_URL"] = "sqlite+aiosqlite:///:memory:"
_upload_dir = tempfile.mkdtemp(prefix="smartfleet-api-test-")
os.environ["UPLOAD_DIR"] = _upload_dir
atexit.register(shutil.rmtree, _upload_dir, ignore_errors=True)

import pytest
from fastapi import HTTPException
from fastapi.testclient import TestClient

from app.api.v1.auth import driver_register, update_driver_profile
from app.main import app
from app.schemas.auth import DriverRegisterRequest, DriverUpdateProfileRequest


def test_business_routes_reject_missing_bearer_token():
    client = TestClient(app)

    for path in (
        "/api/v1/trips",
        "/api/v1/drivers",
        "/api/v1/trucks",
        "/api/v1/alerts",
    ):
        response = client.get(path)
        assert response.status_code == 401, (path, response.status_code)

    response = client.post(
        "/api/v1/telemetry/ping",
        json={
            "truck_plate": "KL 11 AB 1234",
            "latitude": 10.6012,
            "longitude": 76.1855,
            "heading": 350.5,
            "speed_kmh": 46.2,
            "battery_level": 94,
        },
    )
    assert response.status_code == 401

    response = client.put("/api/v1/config/app", json={"system_status": "down"})
    assert response.status_code == 401


def test_driver_cannot_claim_truck_during_registration_or_profile_edit():
    registration = DriverRegisterRequest(
        full_name="Test Driver",
        phone="+14155552671",
        password="test-only-password",
        license_number="TEST-DRIVER-1234",
        assigned_truck_plate="TEST-TRUCK-1",
    )
    with pytest.raises(HTTPException) as registration_error:
        asyncio.run(driver_register(registration, None))
    assert registration_error.value.status_code == 403

    profile = DriverUpdateProfileRequest(assigned_truck_plate="TEST-TRUCK-1")
    with pytest.raises(HTTPException) as profile_error:
        asyncio.run(
            update_driver_profile(
                profile,
                user=SimpleNamespace(role="driver"),
                db=None,
            )
        )
    assert profile_error.value.status_code == 403
