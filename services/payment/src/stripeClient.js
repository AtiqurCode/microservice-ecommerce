import Stripe from "stripe";
import { config } from "./config.js";

/** One shared Stripe client for the whole process. */
export const stripe = config.stripeSecretKey
  ? new Stripe(config.stripeSecretKey)
  : null;

export function requireStripe() {
  if (!stripe) {
    const err = new Error(
      "STRIPE_SECRET_KEY is not set. Add a Stripe test key to the root .env.",
    );
    err.status = 503;
    throw err;
  }
  return stripe;
}
