import re
from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession
from app.core.database import get_db
from app.core.security import verify_password, get_password_hash, create_access_token
from app.models.user import User
from app.models.driver import Driver
from app.models.truck import Truck
from app.schemas.auth import (
    AdminLoginRequest,
    DriverRegisterRequest,
    DriverLoginRequest,
    DriverUpdateProfileRequest,
    LoginRequest,
    TokenResponse,
    DriverOtpRequest,
    DriverOtpVerify,
    UserProfile
)
from app.services.auth_service import (
    get_current_user
)
from app.services.authorization import ADMIN_ROLES
from app.services.twilio_verify import (
    check_verification,
    normalize_phone,
    start_verification,
)

router = APIRouter(prefix="/auth", tags=["Authentication & Session"])

@router.post("/admin-login", response_model=TokenResponse)
async def admin_login(req: AdminLoginRequest, db: AsyncSession = Depends(get_db)):
    try:
        username_digits = re.sub(r"\D", "", normalize_phone(req.username))
    except HTTPException:
        username_digits = ""

    result = await db.execute(
        select(User).filter(User.role == "admin", User.is_active.is_(True))
    )
    admin_user = next(
        (
            candidate
            for candidate in result.scalars().all()
            if username_digits
            and re.sub(r"\D", "", candidate.phone or "") == username_digits
            and candidate.hashed_password
            and verify_password(req.password, candidate.hashed_password)
        ),
        None,
    )
    if not admin_user:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid admin username or password",
        )

    token = create_access_token(
        subject=admin_user.id,
        role="admin",
        phone=admin_user.phone,
        full_name=admin_user.full_name
    )
    return TokenResponse(
        access_token=token,
        token_type="bearer",
        role="admin",
        user_id=admin_user.id,
        phone=admin_user.phone,
        full_name=admin_user.full_name
    )

@router.post("/driver-register", response_model=TokenResponse)
async def driver_register(req: DriverRegisterRequest, db: AsyncSession = Depends(get_db)):
    clean_phone = req.phone.strip()
    if req.assigned_truck_plate:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Truck assignment must be performed by an authorized dispatcher",
        )
    # Check phone uniqueness
    res_phone = await db.execute(
        select(User).filter((User.phone == clean_phone) | (User.phone.like(f"%{clean_phone[-10:]}%")))
    )
    if res_phone.scalars().first():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Driver with phone {clean_phone} is already registered. Please log in."
        )

    # Check license uniqueness
    clean_lic = req.license_number.strip().upper()
    res_lic = await db.execute(
        select(Driver).filter(Driver.license_number == clean_lic)
    )
    if res_lic.scalars().first():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Driving license {clean_lic} is already registered."
        )

    # Create User
    new_user = User(
        phone=clean_phone,
        full_name=req.full_name.strip(),
        role="driver",
        hashed_password=get_password_hash(req.password.strip()),
        is_active=True
    )
    db.add(new_user)
    await db.commit()
    await db.refresh(new_user)

    # Create Driver
    driver = Driver(
        id=new_user.id,
        license_number=clean_lic,
        experience_years=req.experience_years,
        status="available",
        total_trips_completed=0
    )
    db.add(driver)

    await db.commit()

    token = create_access_token(
        subject=new_user.id,
        role="driver",
        phone=new_user.phone,
        full_name=new_user.full_name
    )

    return TokenResponse(
        access_token=token,
        token_type="bearer",
        role="driver",
        user_id=new_user.id,
        phone=new_user.phone,
        full_name=new_user.full_name,
        license_number=clean_lic,
        assigned_truck_plate=None
    )

@router.post("/driver-login", response_model=TokenResponse)
async def driver_login(req: DriverLoginRequest, db: AsyncSession = Depends(get_db)):
    phone_digits = re.sub(r"\D", "", normalize_phone(req.phone))
    result = await db.execute(
        select(User).filter(
            User.role == "driver",
            User.is_active.is_(True),
        )
    )
    user = next(
        (
            candidate
            for candidate in result.scalars().all()
            if re.sub(r"\D", "", candidate.phone or "") == phone_digits
        ),
        None,
    )
    if not user or not user.hashed_password:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Driver phone number not registered. Please sign up."
        )

    if not verify_password(req.password, user.hashed_password):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid PIN or password"
        )

    # Fetch driver profile
    d_res = await db.execute(select(Driver).filter(Driver.id == user.id))
    driver = d_res.scalars().first()

    token = create_access_token(
        subject=user.id,
        role="driver",
        phone=user.phone,
        full_name=user.full_name
    )

    return TokenResponse(
        access_token=token,
        token_type="bearer",
        role="driver",
        user_id=user.id,
        phone=user.phone,
        full_name=user.full_name,
        license_number=driver.license_number if driver else None,
        assigned_truck_plate=driver.current_truck_plate if driver else None
    )

@router.put("/driver-profile", response_model=UserProfile)
async def update_driver_profile(
    req: DriverUpdateProfileRequest,
    user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    if req.assigned_truck_plate is not None and user.role not in ADMIN_ROLES:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Truck assignment must be performed by an authorized dispatcher",
        )
    if req.full_name:
        user.full_name = req.full_name.strip()

    d_res = await db.execute(select(Driver).filter(Driver.id == user.id))
    driver = d_res.scalars().first()

    if not driver:
        driver = Driver(
            id=user.id,
            license_number=req.license_number or f"KL-TEMP-{user.phone[-6:]}",
            experience_years=req.experience_years or 3,
            status="available"
        )
        db.add(driver)

    if req.license_number:
        driver.license_number = req.license_number.strip().upper()
    if req.experience_years is not None:
        driver.experience_years = req.experience_years
    if req.assigned_truck_plate is not None:
        driver.current_truck_plate = req.assigned_truck_plate.strip().upper() if req.assigned_truck_plate else None
        if driver.current_truck_plate:
            t_res = await db.execute(select(Truck).filter(Truck.plate == driver.current_truck_plate))
            truck = t_res.scalars().first()
            if truck:
                truck.assigned_driver_id = user.id

    await db.commit()
    await db.refresh(user)
    if driver:
        await db.refresh(driver)

    return UserProfile(
        id=user.id,
        phone=user.phone,
        full_name=user.full_name,
        role=user.role,
        avatar_url=user.avatar_url,
        is_active=user.is_active,
        license_number=driver.license_number if driver else None,
        experience_years=driver.experience_years if driver else None,
        assigned_truck_plate=driver.current_truck_plate if driver else None
    )

@router.post("/login", response_model=TokenResponse)
async def login(req: LoginRequest, db: AsyncSession = Depends(get_db)):
    phone_clean = req.phone.strip()
    result = await db.execute(select(User).filter((User.phone == phone_clean) | (User.phone.like(f"%{phone_clean[-10:]}%"))))
    user = result.scalars().first()
    if not user or not user.hashed_password:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid phone number or password"
        )

    if not verify_password(req.password, user.hashed_password):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid phone number or password"
        )

    token = create_access_token(
        subject=user.id,
        role=user.role,
        phone=user.phone,
        full_name=user.full_name
    )
    lic = None
    plate = None
    if user.role == "driver":
        d_res = await db.execute(select(Driver).filter(Driver.id == user.id))
        driver = d_res.scalars().first()
        if driver:
            lic = driver.license_number
            plate = driver.current_truck_plate

    return TokenResponse(
        access_token=token,
        token_type="bearer",
        role=user.role,
        user_id=user.id,
        phone=user.phone,
        full_name=user.full_name,
        license_number=lic,
        assigned_truck_plate=plate
    )

@router.post("/driver-otp-request")
async def request_driver_otp(req: DriverOtpRequest, db: AsyncSession = Depends(get_db)):
    phone = normalize_phone(req.phone)
    phone_digits = re.sub(r"\D", "", phone)
    result = await db.execute(
        select(User).filter(User.role == "driver", User.is_active.is_(True))
    )
    user = next(
        (
            candidate
            for candidate in result.scalars().all()
            if re.sub(r"\D", "", candidate.phone or "") == phone_digits
        ),
        None,
    )
    if user:
        await start_verification(phone)
    return {
        "status": "accepted",
        "message": "If the active driver account exists, an OTP was sent.",
    }

@router.post("/driver-otp-verify", response_model=TokenResponse)
async def verify_driver_otp(req: DriverOtpVerify, db: AsyncSession = Depends(get_db)):
    phone = normalize_phone(req.phone)
    if not await check_verification(phone, req.otp):
        raise HTTPException(status_code=400, detail="Invalid or expired OTP code")

    phone_digits = re.sub(r"\D", "", phone)
    result = await db.execute(
        select(User).filter(
            User.role == "driver",
            User.is_active.is_(True),
        )
    )
    user = next(
        (
            candidate
            for candidate in result.scalars().all()
            if re.sub(r"\D", "", candidate.phone or "") == phone_digits
        ),
        None,
    )
    if not user:
        raise HTTPException(status_code=401, detail="Invalid or expired OTP code")

    token = create_access_token(
        subject=user.id,
        role="driver",
        phone=user.phone,
        full_name=user.full_name
    )
    return TokenResponse(
        access_token=token,
        token_type="bearer",
        role="driver",
        user_id=user.id,
        phone=user.phone,
        full_name=user.full_name
    )

@router.get("/me", response_model=UserProfile)
async def get_me(user: User = Depends(get_current_user), db: AsyncSession = Depends(get_db)):
    assigned_plate = None
    lic_num = None
    exp_yrs = None
    if user.role == "driver":
        d_res = await db.execute(select(Driver).filter(Driver.id == user.id))
        driver = d_res.scalars().first()
        if driver:
            assigned_plate = driver.current_truck_plate
            lic_num = driver.license_number
            exp_yrs = driver.experience_years

    return UserProfile(
        id=user.id,
        phone=user.phone,
        full_name=user.full_name,
        role=user.role,
        avatar_url=user.avatar_url,
        is_active=user.is_active,
        license_number=lic_num,
        experience_years=exp_yrs,
        assigned_truck_plate=assigned_plate
    )
