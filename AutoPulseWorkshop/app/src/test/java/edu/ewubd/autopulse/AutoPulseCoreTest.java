package edu.ewubd.autopulse;

import org.junit.Test;
import static org.junit.Assert.*;

public class AutoPulseCoreTest {

    @Test
    public void testPricingStandardFreeMemberWithPromo() {
        PricingEngine.QuoteBreakdown q = PricingEngine.calculateQuote(
                "Periodic Maintenance (Oil & Filter)",
                ServiceBooking.PRIORITY_STANDARD,
                PrefsManager.TIER_FREE,
                "FIRST20"
        );
        assertEquals(2500, q.baseCost);
        assertEquals(0, q.expressFee);
        assertEquals(125, q.platformFee);
        assertEquals(0, q.memberDiscount);
        assertEquals(500, q.promoDiscount);
        assertEquals(2125, q.totalCost);
    }

    @Test
    public void testPricingFreeExpressAndSosCalculation() {
        PricingEngine.QuoteBreakdown exp = PricingEngine.calculateQuote(
                "Periodic Maintenance (Oil & Filter)",
                ServiceBooking.PRIORITY_EXPRESS,
                PrefsManager.TIER_FREE,
                ""
        );
        assertEquals(2500, exp.baseCost);
        assertEquals(500, exp.expressFee);
        assertEquals(150, exp.platformFee);
        assertEquals(3150, exp.totalCost);

        PricingEngine.QuoteBreakdown sos = PricingEngine.calculateQuote(
                "Emergency Roadside SOS",
                ServiceBooking.PRIORITY_EMERGENCY_SOS,
                PrefsManager.TIER_FREE,
                ""
        );
        assertEquals(2200, sos.baseCost);
        assertEquals(0, sos.expressFee);
        assertEquals(110, sos.platformFee);
        assertEquals(2310, sos.totalCost);
    }

    @Test
    public void testPricingPremiumMemberWaivesExpressFeeAndAppliesDiscount() {
        PricingEngine.QuoteBreakdown q = PricingEngine.calculateQuote(
                "Brake Pad & Suspension Repair",
                ServiceBooking.PRIORITY_EXPRESS,
                PrefsManager.TIER_PREMIUM,
                ""
        );
        assertEquals(3200, q.baseCost);
        assertEquals(0, q.expressFee); // Waived for PREMIUM
        assertEquals(160, q.platformFee);
        assertEquals(640, q.memberDiscount); // 20% of 3200
        assertEquals(2720, q.totalCost);
    }

    @Test
    public void testPricingPremiumMemberGetsFreeEmergencySos() {
        PricingEngine.QuoteBreakdown q = PricingEngine.calculateQuote(
                "Emergency Roadside SOS",
                ServiceBooking.PRIORITY_EMERGENCY_SOS,
                PrefsManager.TIER_PREMIUM,
                ""
        );
        assertEquals(0, q.totalCost);
        assertEquals(0, q.platformFee);
        assertEquals(q.baseCost, q.memberDiscount);
    }

    @Test
    public void testAiDiagnosticDetectsBrakeIssue() {
        AiDiagnosticEngine.DiagnosisResult res = AiDiagnosticEngine.diagnoseLocal(
                "My car makes a loud squeaking and grinding noise when braking and pedal feels soft",
                75000,
                "Hybrid"
        );
        assertTrue(res.primaryIssue.contains("Brake"));
        assertEquals("Brake Pad & Suspension Repair", res.recommendedService);
        assertTrue(res.confidencePercent >= 80);
    }

    @Test
    public void testAiDiagnosticDetectsAcIssue() {
        AiDiagnosticEngine.DiagnosisResult res = AiDiagnosticEngine.diagnoseLocal(
                "AC is blowing warm air and cabin cooling is weak",
                45000,
                "Octane / Petrol"
        );
        assertTrue(res.primaryIssue.contains("AC"));
        assertEquals("AC Cooling & Electrical Systems", res.recommendedService);
    }

    @Test
    public void testServiceBookingStageTransitions() {
        ServiceBooking b = new ServiceBooking(
                "BK1", "01700000000", "Demo Customer", "DHK-11", "Toyota Axio", "Periodic Maintenance (Oil & Filter)",
                "Aftabnagar", "2026-12-05", "11:00 AM", 0, ServiceBooking.STATUS_PENDING,
                "", 2500, 0, 125, 2625, "", "", 0, 1000L
        );
        assertEquals(20, b.getProgressPercent());
        assertEquals(ServiceBooking.STATUS_DIAGNOSTIC, b.getNextStatus());
        b.status = ServiceBooking.STATUS_IN_BAY;
        assertEquals(70, b.getProgressPercent());
        assertEquals(ServiceBooking.STATUS_QUALITY_CHECK, b.getNextStatus());
        b.status = ServiceBooking.STATUS_QUALITY_CHECK;
        assertEquals(ServiceBooking.STATUS_COMPLETED, b.getNextStatus());
    }
}
