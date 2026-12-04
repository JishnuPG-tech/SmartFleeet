from fastapi import HTTPException, status

from app.models.trip import Trip
from app.models.user import User

ADMIN_ROLES = {"admin", "dispatcher", "super_admin"}


def assert_trip_access(user: User, trip: Trip) -> None:
    if user.role in ADMIN_ROLES:
        return
    if user.role != "driver" or trip.driver_id != user.id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Trip is not assigned to this user",
        )


def assert_assigned_driver(user: User, trip: Trip) -> None:
    if user.role != "driver" or trip.driver_id != user.id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Trip is not assigned to this driver",
        )
