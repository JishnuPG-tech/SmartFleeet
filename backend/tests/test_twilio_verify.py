import os

os.environ["JWT_SECRET"] = "unit-test-only-secret-that-is-long-enough"

import pytest
from fastapi import HTTPException
from sqlalchemy import create_engine, text

from app.core.config import settings
from app.core.database import _redact_legacy_pod_otps
from app.services.twilio_verify import _service_url, normalize_phone


def test_normalize_phone_requires_e164_and_returns_canonical_value():
    assert normalize_phone("+1 (415) 555-2671") == "+14155552671"

    with pytest.raises(HTTPException) as error:
        normalize_phone("4155552671")

    assert error.value.status_code == 422


def test_twilio_service_url_fails_closed_without_provider_secrets(monkeypatch):
    monkeypatch.setattr(settings, "TWILIO_ACCOUNT_SID", "")
    monkeypatch.setattr(settings, "TWILIO_AUTH_TOKEN", "")
    monkeypatch.setattr(settings, "TWILIO_VERIFY_SERVICE_SID", "")

    with pytest.raises(HTTPException) as error:
        _service_url("Verifications")

    assert error.value.status_code == 503


def test_legacy_sample_credentials_and_delivery_otps_are_redacted():
    engine = create_engine("sqlite:///:memory:")
    with engine.begin() as connection:
        connection.execute(
            text(
                "CREATE TABLE users (id INTEGER PRIMARY KEY, phone TEXT, hashed_password TEXT)"
            )
        )
        connection.execute(
            text(
                "INSERT INTO users (phone, hashed_password) "
                "VALUES ('+91 98950 00000', 'legacy-hash'), ('+91 90000 00000', 'keep-hash')"
            )
        )
        connection.execute(
            text(
                "CREATE TABLE proof_of_delivery (id INTEGER PRIMARY KEY, otp_code TEXT)"
            )
        )
        connection.execute(
            text("INSERT INTO proof_of_delivery (otp_code) VALUES ('5824')")
        )

        _redact_legacy_pod_otps(connection)

        users = connection.execute(
            text("SELECT phone, hashed_password FROM users ORDER BY phone")
        ).all()
        otp = connection.execute(
            text("SELECT otp_code FROM proof_of_delivery")
        ).scalar_one()

    assert users == [("+91 90000 00000", "keep-hash"), ("+91 98950 00000", None)]
    assert otp == "VERIFIED"
    engine.dispose()
