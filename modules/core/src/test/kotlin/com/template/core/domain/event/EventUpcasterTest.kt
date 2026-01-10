package com.template.core.domain.event

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("EventUpcaster")
class EventUpcasterTest {
    private val objectMapper = ObjectMapper()

    // ============================================================
    // Test Upcasters
    // ============================================================

    /**
     * V1 -> V2: Add default locale field
     */
    private class TestEventV1toV2Upcaster : EventUpcaster<DomainEvent> {
        override val eventType: String = "com.template.test.test-event"
        override val fromVersion: Int = 1
        override val toVersion: Int = 2

        override fun upcast(payload: ObjectNode): ObjectNode =
            payload.apply {
                if (!has("locale")) {
                    put("locale", "en")
                }
            }
    }

    /**
     * V2 -> V3: Split name into firstName and lastName
     */
    private class TestEventV2toV3Upcaster : EventUpcaster<DomainEvent> {
        override val eventType: String = "com.template.test.test-event"
        override val fromVersion: Int = 2
        override val toVersion: Int = 3

        override fun upcast(payload: ObjectNode): ObjectNode =
            payload.apply {
                val name = get("name")?.asText() ?: ""
                val parts = name.split(" ", limit = 2)
                put("firstName", parts.getOrElse(0) { "" })
                put("lastName", parts.getOrElse(1) { "" })
                remove("name")
            }
    }

    /**
     * V3 -> V4: Add computed displayName
     */
    private class TestEventV3toV4Upcaster : EventUpcaster<DomainEvent> {
        override val eventType: String = "com.template.test.test-event"
        override val fromVersion: Int = 3
        override val toVersion: Int = 4

        override fun upcast(payload: ObjectNode): ObjectNode =
            payload.apply {
                val firstName = get("firstName")?.asText() ?: ""
                val lastName = get("lastName")?.asText() ?: ""
                put("displayName", "$firstName $lastName".trim())
            }
    }

    // ============================================================
    // Tests
    // ============================================================

    @Nested
    @DisplayName("Single Upcaster")
    inner class SingleUpcasterTest {
        @Test
        fun `should add default field when upcasting V1 to V2`() {
            val upcaster = TestEventV1toV2Upcaster()
            val v1Payload =
                objectMapper.createObjectNode().apply {
                    put("id", "123")
                    put("name", "John Doe")
                }

            val result = upcaster.upcast(v1Payload)

            assertEquals("en", result.get("locale").asText())
            assertEquals("123", result.get("id").asText())
            assertEquals("John Doe", result.get("name").asText())
        }

        @Test
        fun `should not override existing field when upcasting`() {
            val upcaster = TestEventV1toV2Upcaster()
            val v1Payload =
                objectMapper.createObjectNode().apply {
                    put("id", "123")
                    put("locale", "ko") // Already has locale
                }

            val result = upcaster.upcast(v1Payload)

            assertEquals("ko", result.get("locale").asText())
        }

        @Test
        fun `should split name field when upcasting V2 to V3`() {
            val upcaster = TestEventV2toV3Upcaster()
            val v2Payload =
                objectMapper.createObjectNode().apply {
                    put("name", "John Doe")
                    put("locale", "en")
                }

            val result = upcaster.upcast(v2Payload)

            assertEquals("John", result.get("firstName").asText())
            assertEquals("Doe", result.get("lastName").asText())
            assertFalse(result.has("name"))
            assertEquals("en", result.get("locale").asText())
        }

        @Test
        fun `should handle single word name`() {
            val upcaster = TestEventV2toV3Upcaster()
            val v2Payload =
                objectMapper.createObjectNode().apply {
                    put("name", "Madonna")
                }

            val result = upcaster.upcast(v2Payload)

            assertEquals("Madonna", result.get("firstName").asText())
            assertEquals("", result.get("lastName").asText())
        }

        @Test
        fun `canUpcast should return true for matching type and version`() {
            val upcaster = TestEventV1toV2Upcaster()

            assertTrue(upcaster.canUpcast("com.template.test.test-event", 1))
        }

        @Test
        fun `canUpcast should return false for non-matching type`() {
            val upcaster = TestEventV1toV2Upcaster()

            assertFalse(upcaster.canUpcast("com.template.test.other-event", 1))
        }

        @Test
        fun `canUpcast should return false for non-matching version`() {
            val upcaster = TestEventV1toV2Upcaster()

            assertFalse(upcaster.canUpcast("com.template.test.test-event", 2))
        }
    }

    @Nested
    @DisplayName("UpcasterChain")
    inner class UpcasterChainTest {
        @Test
        fun `should upcast through single version with String payload`() {
            val chain = UpcasterChain(listOf(TestEventV1toV2Upcaster()))
            val v1Payload = """{"id":"123","name":"John Doe"}"""

            val (version, payload) = chain.upcast("com.template.test.test-event", 1, v1Payload)

            assertEquals(2, version)
            val node = objectMapper.readTree(payload)
            assertEquals("en", node.get("locale").asText())
        }

        @Test
        fun `should upcast through multiple versions V1 to V3`() {
            val chain =
                UpcasterChain(
                    listOf(
                        TestEventV1toV2Upcaster(),
                        TestEventV2toV3Upcaster(),
                    ),
                )
            val v1Payload = """{"id":"123","name":"John Doe"}"""

            val (version, payload) = chain.upcast("com.template.test.test-event", 1, v1Payload)

            assertEquals(3, version)
            val node = objectMapper.readTree(payload)
            assertEquals("en", node.get("locale").asText())
            assertEquals("John", node.get("firstName").asText())
            assertEquals("Doe", node.get("lastName").asText())
            assertFalse(node.has("name"))
        }

        @Test
        fun `should upcast through all versions V1 to V4`() {
            val chain =
                UpcasterChain(
                    listOf(
                        TestEventV1toV2Upcaster(),
                        TestEventV2toV3Upcaster(),
                        TestEventV3toV4Upcaster(),
                    ),
                )
            val v1Payload = """{"id":"123","name":"John Doe"}"""

            val (version, payload) = chain.upcast("com.template.test.test-event", 1, v1Payload)

            assertEquals(4, version)
            val node = objectMapper.readTree(payload)
            assertEquals("en", node.get("locale").asText())
            assertEquals("John", node.get("firstName").asText())
            assertEquals("Doe", node.get("lastName").asText())
            assertEquals("John Doe", node.get("displayName").asText())
        }

        @Test
        fun `should upcast starting from intermediate version V2 to V4`() {
            val chain =
                UpcasterChain(
                    listOf(
                        TestEventV1toV2Upcaster(),
                        TestEventV2toV3Upcaster(),
                        TestEventV3toV4Upcaster(),
                    ),
                )
            val v2Payload = """{"id":"123","name":"Jane Smith","locale":"ko"}"""

            val (version, payload) = chain.upcast("com.template.test.test-event", 2, v2Payload)

            assertEquals(4, version)
            val node = objectMapper.readTree(payload)
            assertEquals("ko", node.get("locale").asText())
            assertEquals("Jane", node.get("firstName").asText())
            assertEquals("Smith", node.get("lastName").asText())
            assertEquals("Jane Smith", node.get("displayName").asText())
        }

        @Test
        fun `should return same version when no upcaster matches`() {
            val chain = UpcasterChain(listOf(TestEventV1toV2Upcaster()))
            val payload = """{"id":"123"}"""

            val (version, _) = chain.upcast("com.template.test.unknown-event", 1, payload)

            assertEquals(1, version)
        }

        @Test
        fun `should upcast ObjectNode payload`() {
            val chain = UpcasterChain(listOf(TestEventV1toV2Upcaster()))
            val v1Payload =
                objectMapper.createObjectNode().apply {
                    put("id", "123")
                    put("name", "John Doe")
                }

            val (version, node) = chain.upcast("com.template.test.test-event", 1, v1Payload)

            assertEquals(2, version)
            assertEquals("en", node.get("locale").asText())
        }

        @Test
        fun `getLatestVersion should return highest toVersion`() {
            val chain =
                UpcasterChain(
                    listOf(
                        TestEventV1toV2Upcaster(),
                        TestEventV2toV3Upcaster(),
                        TestEventV3toV4Upcaster(),
                    ),
                )

            assertEquals(4, chain.getLatestVersion("com.template.test.test-event"))
        }

        @Test
        fun `getLatestVersion should return 1 for unknown event type`() {
            val chain = UpcasterChain(listOf(TestEventV1toV2Upcaster()))

            assertEquals(1, chain.getLatestVersion("com.template.test.unknown-event"))
        }

        @Test
        fun `needsUpcasting should return true when upcaster exists`() {
            val chain =
                UpcasterChain(
                    listOf(
                        TestEventV1toV2Upcaster(),
                        TestEventV2toV3Upcaster(),
                    ),
                )

            assertTrue(chain.needsUpcasting("com.template.test.test-event", 1))
            assertTrue(chain.needsUpcasting("com.template.test.test-event", 2))
        }

        @Test
        fun `needsUpcasting should return false when no upcaster exists`() {
            val chain =
                UpcasterChain(
                    listOf(
                        TestEventV1toV2Upcaster(),
                        TestEventV2toV3Upcaster(),
                    ),
                )

            assertFalse(chain.needsUpcasting("com.template.test.test-event", 3))
            assertFalse(chain.needsUpcasting("com.template.test.unknown-event", 1))
        }
    }

    @Nested
    @DisplayName("EventUpcasterRegistry")
    inner class EventUpcasterRegistryTest {
        @Test
        fun `should register and retrieve upcaster chain`() {
            val registry = EventUpcasterRegistry()
            val upcasters = listOf(TestEventV1toV2Upcaster())

            registry.register("com.template.test.test-event", upcasters)

            val chain = registry.getChain("com.template.test.test-event")
            assertTrue(chain != null)
        }

        @Test
        fun `should return null for unregistered event type`() {
            val registry = EventUpcasterRegistry()

            val chain = registry.getChain("com.template.test.unknown-event")

            assertTrue(chain == null)
        }

        @Test
        fun `upcastIfNeeded should upcast when chain exists`() {
            val registry = EventUpcasterRegistry()
            registry.register(
                "com.template.test.test-event",
                listOf(TestEventV1toV2Upcaster()),
            )
            val v1Payload = """{"id":"123","name":"John"}"""

            val (version, payload) =
                registry.upcastIfNeeded(
                    "com.template.test.test-event",
                    1,
                    v1Payload,
                )

            assertEquals(2, version)
            val node = objectMapper.readTree(payload)
            assertEquals("en", node.get("locale").asText())
        }

        @Test
        fun `upcastIfNeeded should return original when no chain exists`() {
            val registry = EventUpcasterRegistry()
            val payload = """{"id":"123"}"""

            val (version, resultPayload) =
                registry.upcastIfNeeded(
                    "com.template.test.unknown-event",
                    1,
                    payload,
                )

            assertEquals(1, version)
            assertEquals(payload, resultPayload)
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    inner class EdgeCasesTest {
        @Test
        fun `should handle empty payload`() {
            val chain = UpcasterChain(listOf(TestEventV1toV2Upcaster()))
            val emptyPayload = """{}"""

            val (version, payload) = chain.upcast("com.template.test.test-event", 1, emptyPayload)

            assertEquals(2, version)
            val node = objectMapper.readTree(payload)
            assertEquals("en", node.get("locale").asText())
        }

        @Test
        fun `should handle null values in payload`() {
            val upcaster = TestEventV2toV3Upcaster()
            val payload =
                objectMapper.createObjectNode().apply {
                    putNull("name")
                }

            val result = upcaster.upcast(payload)

            // When name is null, asText() returns "null" string, split results in ["null"]
            assertEquals("null", result.get("firstName").asText())
            assertEquals("", result.get("lastName").asText())
        }

        @Test
        fun `should preserve unknown fields during upcast`() {
            val chain = UpcasterChain(listOf(TestEventV1toV2Upcaster()))
            val payload = """{"id":"123","name":"John","customField":"preserved"}"""

            val (_, resultPayload) = chain.upcast("com.template.test.test-event", 1, payload)

            val node = objectMapper.readTree(resultPayload)
            assertEquals("preserved", node.get("customField").asText())
        }

        @Test
        fun `should handle chain with unordered upcasters`() {
            // Register upcasters in non-sequential order
            val chain =
                UpcasterChain(
                    listOf(
                        TestEventV3toV4Upcaster(),
                        TestEventV1toV2Upcaster(),
                        TestEventV2toV3Upcaster(),
                    ),
                )
            val v1Payload = """{"id":"123","name":"John Doe"}"""

            val (version, payload) = chain.upcast("com.template.test.test-event", 1, v1Payload)

            assertEquals(4, version)
            val node = objectMapper.readTree(payload)
            assertEquals("John Doe", node.get("displayName").asText())
        }
    }
}
