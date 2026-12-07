package edu.ewubd.autopulse;

public class PricingEngine {

    public static class QuoteBreakdown {
        public int baseCost;
        public int expressFee;
        public int platformFee;
        public int memberDiscount;
        public int promoDiscount;
        public int totalCost;
        public String promoMessage;
    }

    public static int getBasePriceForService(String serviceType) {
        if (serviceType == null) return 2000;
        String lower = serviceType.toLowerCase();
        if (lower.contains("periodic") || lower.contains("oil")) return 2500;
        if (lower.contains("engine") || lower.contains("transmission")) return 4500;
        if (lower.contains("brake") || lower.contains("suspension")) return 3200;
        if (lower.contains("ac") || lower.contains("electrical")) return 2800;
        if (lower.contains("tire") || lower.contains("wheel") || lower.contains("alignment")) return 1800;
        if (lower.contains("battery") || lower.contains("alternator")) return 3500;
        if (lower.contains("wash") || lower.contains("detailing")) return 1500;
        if (lower.contains("emergency") || lower.contains("sos")) return 2200;
        return 2400;
    }

    public static QuoteBreakdown calculateQuote(
            String serviceType,
            int priority,
            String membershipTier,
            String promoCode) {

        QuoteBreakdown q = new QuoteBreakdown();
        boolean isPremium = PrefsManager.TIER_PREMIUM.equals(membershipTier);
        boolean isSos = (priority == ServiceBooking.PRIORITY_EMERGENCY_SOS)
                || (serviceType != null && serviceType.toLowerCase().contains("sos"));

        q.baseCost = getBasePriceForService(serviceType);

        // PREMIUM customers get completely FREE Emergency SOS dispatch
        if (isPremium && isSos) {
            q.expressFee = 0;
            q.platformFee = 0;
            q.memberDiscount = q.baseCost;
            q.promoDiscount = 0;
            q.totalCost = 0;
            q.promoMessage = "PREMIUM Perk: Free Emergency SOS Dispatch!";
            return q;
        }

        // Express bay adds 20%, waived (free) for PREMIUM members
        if (priority == ServiceBooking.PRIORITY_EXPRESS && !isPremium) {
            q.expressFee = (int) Math.round(q.baseCost * 0.20);
        } else {
            q.expressFee = 0;
        }

        // 5% platform booking commission
        q.platformFee = (int) Math.round((q.baseCost + q.expressFee) * 0.05);

        // PREMIUM gets 20% service discount
        if (isPremium) {
            q.memberDiscount = (int) Math.round(q.baseCost * 0.20);
        } else {
            q.memberDiscount = 0;
        }

        // Promo code discount
        String code = promoCode == null ? "" : promoCode.trim().toUpperCase();
        if ("FIRST20".equals(code)) {
            q.promoDiscount = Math.min(600, (int) Math.round(q.baseCost * 0.20));
            q.promoMessage = "FIRST20 applied (-" + q.promoDiscount + " BDT)";
        } else if ("AUTOPRO15".equals(code)) {
            q.promoDiscount = Math.min(500, (int) Math.round(q.baseCost * 0.15));
            q.promoMessage = "AUTOPRO15 applied (-" + q.promoDiscount + " BDT)";
        } else if ("FREETOW".equals(code)) {
            if (isSos) {
                q.promoDiscount = 500;
                q.promoMessage = "FREETOW SOS discount (-500 BDT)";
            } else {
                q.promoDiscount = 0;
                q.promoMessage = "FREETOW is valid for Emergency SOS bookings";
            }
        } else if (!code.isEmpty()) {
            q.promoDiscount = 0;
            q.promoMessage = "Invalid promo code (try FIRST20 or AUTOPRO15)";
        } else {
            q.promoDiscount = 0;
            q.promoMessage = isPremium && priority == ServiceBooking.PRIORITY_EXPRESS
                    ? "PREMIUM Perk: Free Express Priority Bay!"
                    : "";
        }

        int subtotal = Math.max(0, q.baseCost + q.expressFee + q.platformFee - q.memberDiscount - q.promoDiscount);
        q.totalCost = Math.max(100, subtotal);
        return q;
    }
}
