package com.younes.pharmadex

import com.younes.pharmadex.data.CloudCatalogRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A slide's external link is handed to the system browser, so the check that decides whether it may
 * be opened is proved on its own: only https, only with a host, and nothing that carries credentials.
 */
class HomeSlideLinkTest {

    @Test fun aPlainHttpsLinkIsOpenable() {
        assertTrue(CloudCatalogRepository.isOpenableHttpsLink("https://example.com"))
        assertTrue(CloudCatalogRepository.isOpenableHttpsLink("https://example.com/path?q=1#top"))
        assertTrue(CloudCatalogRepository.isOpenableHttpsLink("  https://sub.example.com/a  "))
        assertTrue(CloudCatalogRepository.isOpenableHttpsLink("HTTPS://EXAMPLE.COM"))
    }

    @Test fun everythingElseIsRefused() {
        val refused = listOf(
            null, "", "   ", "http://example.com", "javascript:alert(1)", "data:text/html,<b>x",
            "https://", "https:///path", "ftp://example.com", "example.com", "//example.com",
            "https://user:pass@example.com", "intent://scan/#Intent;scheme=zxing;end",
        )
        refused.forEach {
            assertFalse("must refuse <$it>", CloudCatalogRepository.isOpenableHttpsLink(it))
        }
    }
}
