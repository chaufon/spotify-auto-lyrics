package app.autolyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackGateTest {
    @Test fun newIdIsClaimed() { val g = TrackGate(); assertTrue(g.claim("a")); assertEquals("a", g.current) }
    @Test fun sameIdIsClaimedOnce() { val g = TrackGate(); g.claim("a"); assertFalse(g.claim("a")) }
    @Test fun seededIdIsNotClaimed() { val g = TrackGate(); g.seed("a"); assertFalse(g.claim("a")); assertTrue(g.claim("b")) }
    @Test fun returningToEarlierIdIsClaimedAgain() { val g = TrackGate(); g.claim("a"); g.claim("b"); assertTrue(g.claim("a")) }
}
