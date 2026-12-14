import { config } from "./config.js";

/**
 * Require a Sanctum admin token (validated via Auth service).
 * Used only for /api/admin/* read surfaces in the payment service.
 */
export async function requireAdmin(req, res, next) {
  const header = req.headers.authorization || "";
  if (!header.startsWith("Bearer ")) {
    return res.status(401).json({ message: "Unauthorized" });
  }

  try {
    const response = await fetch(`${config.authServiceUrl}/api/me`, {
      headers: {
        Accept: "application/json",
        Authorization: header,
      },
    });

    if (!response.ok) {
      return res.status(401).json({ message: "Unauthorized" });
    }

    const user = await response.json();
    if (!user || user.role !== "admin") {
      return res.status(403).json({ message: "Admin only" });
    }

    req.adminUser = user;
    return next();
  } catch (error) {
    console.error("[payment] admin auth failed:", error.message);
    return res.status(503).json({ message: "Auth service unavailable" });
  }
}
