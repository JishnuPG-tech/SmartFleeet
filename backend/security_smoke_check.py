import os
os.environ["JWT_SECRET"] = "unit-test-secret-key-that-is-at-least-32-chars-long"

import httpx
import asyncio
import app.models
from app.main import app
from app.core.database import engine, init_db

async def verify_unauthenticated_business_routes_are_denied():
    try:
        await init_db()
        transport = httpx.ASGITransport(app=app)
        async with httpx.AsyncClient(transport=transport, base_url="http://testserver", timeout=10.0) as client:
            assert (await client.get("/health")).status_code == 200

            for path in (
                "/api/v1/trips",
                "/api/v1/drivers",
                "/api/v1/trucks",
                "/api/v1/alerts",
            ):
                response = await client.get(path)
                assert response.status_code == 401, (path, response.status_code, response.text)

            response = await client.post(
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
            assert response.status_code == 401, response.text

            response = await client.post(
                "/api/v1/auth/admin-login",
                json={"username": "+91 98950 00000", "password": "1234"},
            )
            assert response.status_code == 401, response.text
    finally:
        await engine.dispose()


if __name__ == "__main__":
    asyncio.run(verify_unauthenticated_business_routes_are_denied())
    print("Unauthenticated route checks passed.")
