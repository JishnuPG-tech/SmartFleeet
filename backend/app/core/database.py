import os
from typing import AsyncGenerator
from sqlalchemy.ext.asyncio import create_async_engine, AsyncSession, async_sessionmaker
from sqlalchemy import inspect, text
from app.core.config import settings
from app.models.base import Base

connect_args = {}
if "sqlite" in settings.async_database_url:
    connect_args["check_same_thread"] = False

engine = create_async_engine(
    settings.async_database_url,
    echo=settings.DB_ECHO,
    future=True,
    connect_args=connect_args
)

AsyncSessionLocal = async_sessionmaker(
    bind=engine,
    class_=AsyncSession,
    expire_on_commit=False,
    autoflush=False
)

async def get_db() -> AsyncGenerator[AsyncSession, None]:
    async with AsyncSessionLocal() as session:
        try:
            yield session
        finally:
            await session.close()

async def init_db():
    import app.models  # Ensure all models are loaded
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)
        await conn.run_sync(_ensure_trip_recipient_phone)
        await conn.run_sync(_redact_legacy_pod_otps)


def _ensure_trip_recipient_phone(connection):
    columns = {column["name"] for column in inspect(connection).get_columns("trips")}
    if "recipient_phone" not in columns:
        connection.execute(text("ALTER TABLE trips ADD COLUMN recipient_phone VARCHAR(20)"))


def _redact_legacy_pod_otps(connection):
    if inspect(connection).has_table("proof_of_delivery"):
        pod_columns = {
            column["name"]
            for column in inspect(connection).get_columns("proof_of_delivery")
        }
        if "otp_code" in pod_columns:
            connection.execute(
                text(
                    "UPDATE proof_of_delivery SET otp_code = 'VERIFIED' "
                    "WHERE otp_code IS NOT NULL AND otp_code != 'VERIFIED'"
                )
            )
    if inspect(connection).has_table("users"):
        user_columns = {
            column["name"] for column in inspect(connection).get_columns("users")
        }
        if {"phone", "hashed_password"} <= user_columns:
            connection.execute(
                text(
                    "UPDATE users SET hashed_password = NULL "
                    "WHERE phone IN ('+91 98950 00000', '+91 94471 23456', "
                    "'+91 98460 78901', '+91 97455 11223')"
                )
            )
