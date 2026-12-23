package com.kavachcall

import com.kavachcall.data.guardian.RelayClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Relay URL policy: only https (or localhost http for development) — no plaintext
 * exfiltration paths. Non-conforming URLs fail before any network I/O.
 */
class RelayClientPolicyTest {

    @Test
    fun plaintextRemoteUrlIsRejectedWithoutNetwork() = runBlocking {
        val client = RelayClient()
        val res = client.postAlert("http://evil.example.com/hook", "token", "{}")
        assertTrue("got $res", res is RelayClient.Response.Failure)
        assertTrue((res as RelayClient.Response.Failure).reason.contains("https"))
    }

    @Test
    fun malformedUrlFailsClosed() = runBlocking {
        val client = RelayClient()
        val res = client.postAlert("not a url", "token", "{}")
        assertTrue("got $res", res is RelayClient.Response.Failure)
    }
}
