package com.bonzibuddy.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdatesTest {
    @Test public void comparaVersoes() {
        assertTrue(Updates.compare("1.10", "1.9") > 0);
        assertTrue(Updates.compare("1.4", "1.4.1") < 0);
        assertEquals(0, Updates.compare("1.5", "1.5.0"));
    }

    @Test public void achaAMaisNova() throws Exception {
        String u = "https://github.com/sleep10dev/Bonzidroid/releases/tag/";
        Updates n = Updates.newest("[{'tag_name':'releaase','name':'Bonzidroid','html_url':'x','assets':[{'name':'Bonzidroid-1.3-release.apk'}]},"
                + "{'tag_name':'v1.10','html_url':'" + u + "v1.10'},{'tag_name':'v9.9','prerelease':true},{'tag_name':'v1.4'}]");
        assertEquals("1.10", n.version);
        assertEquals(u + "v1.10", n.page);
        assertEquals("https://github.com/sleep10dev/Bonzidroid/releases",
                Updates.newest("[{'tag_name':'v2.0','html_url':'https://malvado.com'}]").page);
        assertNull(Updates.newest("[]"));
    }
}
