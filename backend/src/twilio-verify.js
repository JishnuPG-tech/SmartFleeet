function getServiceUrl(action) {
  const accountSid = process.env.TWILIO_ACCOUNT_SID;
  const authToken = process.env.TWILIO_AUTH_TOKEN;
  const serviceSid = process.env.TWILIO_VERIFY_SERVICE_SID;
  if (!accountSid || !authToken || !serviceSid) {
    const error = new Error("OTP delivery is not configured");
    error.statusCode = 503;
    throw error;
  }
  return {
    accountSid,
    authToken,
    url: `https://verify.twilio.com/v2/Services/${encodeURIComponent(serviceSid)}/${action}`,
  };
}

async function post(action, fields) {
  const { accountSid, authToken, url } = getServiceUrl(action);
  let response;
  try {
    response = await fetch(url, {
      method: "POST",
      headers: {
        Authorization: `Basic ${Buffer.from(`${accountSid}:${authToken}`).toString("base64")}`,
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: new URLSearchParams(fields),
      signal: AbortSignal.timeout(10000),
    });
  } catch (cause) {
    const error = new Error("OTP provider is unavailable", { cause });
    error.statusCode = 502;
    throw error;
  }
  if (!response.ok) {
    const error = new Error("OTP provider request failed");
    error.statusCode = 502;
    throw error;
  }
  return response.json();
}

async function startVerification(phone) {
  await post("Verifications", { To: phone, Channel: "sms" });
}

async function checkVerification(phone, code) {
  const result = await post("VerificationCheck", { To: phone, Code: code });
  return result.status === "approved";
}

module.exports = { startVerification, checkVerification };
