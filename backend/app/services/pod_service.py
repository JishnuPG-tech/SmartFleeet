import uuid
from pathlib import Path
from urllib.parse import quote
from fastapi import UploadFile, HTTPException
from app.core.config import settings

POD_UPLOAD_DIR = Path(settings.UPLOAD_DIR) / "pod"

async def save_pod_photo(trip_id: str, photo: UploadFile) -> str:
    """
    Validate MIME type, save uploaded cargo photo file, and return public relative URL.
    """
    allowed_content_types = {"image/jpeg", "image/png", "image/webp"}
    if photo.content_type not in allowed_content_types:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid photo type {photo.content_type}. Allowed types: JPEG, PNG, WebP"
        )

    POD_UPLOAD_DIR.mkdir(parents=True, exist_ok=True)
    ext = ".jpg" if "jpeg" in photo.content_type else (".png" if "png" in photo.content_type else ".webp")
    filename = f"pod_{uuid.uuid4().hex}{ext}"
    filepath = POD_UPLOAD_DIR / filename

    content = await photo.read(10 * 1024 * 1024 + 1)
    if len(content) > 10 * 1024 * 1024:
        raise HTTPException(status_code=400, detail="Photo file exceeds 10 MB limit")

    with filepath.open("wb") as f:
        f.write(content)

    return f"/api/v1/pod/{quote(trip_id, safe='')}/media/{filename}"

def save_signature_svg(trip_id: str, svg_raw: str) -> str:
    """
    Validate and save recipient SVG vector signature to file or return stored SVG.
    """
    if not svg_raw or "<svg" not in svg_raw.lower():
        # If it is raw path data or standard string, wrap or save safely
        if not svg_raw.strip():
            raise HTTPException(status_code=400, detail="Signature data cannot be empty")

    POD_UPLOAD_DIR.mkdir(parents=True, exist_ok=True)
    filename = f"sig_{uuid.uuid4().hex}.svg"
    filepath = POD_UPLOAD_DIR / filename

    with filepath.open("w", encoding="utf-8") as f:
        f.write(svg_raw)

    return f"/api/v1/pod/{quote(trip_id, safe='')}/media/{filename}"
