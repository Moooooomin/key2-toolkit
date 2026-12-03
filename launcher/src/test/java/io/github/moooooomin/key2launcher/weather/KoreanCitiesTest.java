package io.github.moooooomin.key2launcher.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class KoreanCitiesTest {

    @Test
    public void findsShortAndOfficialNames() {
        assertEquals("서울", KoreanCities.find("서울")[0]);
        assertEquals("서울", KoreanCities.find("서울특별시")[0]);
        assertEquals("부산", KoreanCities.find("부산광역시")[0]);
        assertEquals("대전", KoreanCities.find(" 대전시 ")[0]);
        assertEquals("세종", KoreanCities.find("세종특별자치시")[0]);
        assertNotNull(KoreanCities.find("제주"));
    }

    @Test
    public void busanCoordinatesAreTheCity() {
        Object[] busan = KoreanCities.find("부산");
        assertEquals(35.18, (double) busan[1], 0.05);
        assertEquals(129.08, (double) busan[2], 0.05);
    }

    @Test
    public void unknownReturnsNull() {
        assertNull(KoreanCities.find("Tokyo"));
        assertNull(KoreanCities.find(""));
        assertNull(KoreanCities.find(null));
    }
}
