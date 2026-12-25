package com.trevorism.service

import com.google.pubsub.v1.PubsubMessage
import com.trevorism.https.SecureHttpClient
import com.trevorism.model.ElevatedTopic
import io.micronaut.http.HttpRequest
import io.micronaut.http.MutableHttpRequest
import io.micronaut.security.authentication.ServerAuthentication
import org.junit.jupiter.api.Test

class PubSubEventServiceTest {

    @Test
    void testCallerTokenIsForwardedAndNotElevated() {
        boolean minted = false
        PubSubEventService service = new PubSubEventService()
        service.topicElevationService = elevationService(true, { minted = true; "internal-token" })

        Map attributes = buildAttributes(service, "testResult", requestWithAuthorization("Bearer caller-token"))

        assert attributes.get(SecureHttpClient.AUTHORIZATION) == "Bearer caller-token"
        assert !minted
    }

    @Test
    void testAnonymousEventOnElevatedTopicGetsInternalToken() {
        PubSubEventService service = new PubSubEventService()
        service.topicElevationService = elevationService(true, { "internal-token" })

        Map attributes = buildAttributes(service, "testResult", HttpRequest.POST("/event/testResult", [:]))

        assert attributes.get(SecureHttpClient.AUTHORIZATION) == "Bearer internal-token"
    }

    @Test
    void testAnonymousEventOnUnlistedTopicIsNotElevated() {
        PubSubEventService service = new PubSubEventService()
        service.topicElevationService = elevationService(false, { "internal-token" })

        Map attributes = buildAttributes(service, "somethingElse", HttpRequest.POST("/event/somethingElse", [:]))

        assert !attributes.containsKey(SecureHttpClient.AUTHORIZATION)
    }

    @Test
    void testMintFailureDegradesToNoElevation() {
        PubSubEventService service = new PubSubEventService()
        service.topicElevationService = elevationService(true, { null })

        Map attributes = buildAttributes(service, "testResult", HttpRequest.POST("/event/testResult", [:]))

        assert !attributes.containsKey(SecureHttpClient.AUTHORIZATION)
    }

    @Test
    void testNonBearerAuthorizationHeaderIsNotForwarded() {
        PubSubEventService service = new PubSubEventService()
        service.topicElevationService = elevationService(false, { "internal-token" })

        Map attributes = buildAttributes(service, "testResult", requestWithAuthorization("Basic abc123"))

        assert !attributes.containsKey(SecureHttpClient.AUTHORIZATION)
    }

    @Test
    void testMessageCarriesTheTopicContentTypeAndPayload() {
        PubsubMessage message = buildMessage('{"a":"b"}', "testResult", HttpRequest.POST("/event/testResult", [:]))

        assert message.attributesMap.get("topic") == "testResult"
        assert message.attributesMap.get("Content-Type") == "application/json"
        assert message.data.toStringUtf8() == '{"a":"b"}'
    }

    @Test
    void testCorrelationIdHeaderIsForwardedOnTheMessage() {
        MutableHttpRequest<?> request = HttpRequest.POST("/event/testResult", [:]).header("X-Correlation-ID", "corr-1234")

        PubsubMessage message = buildMessage('{}', "testResult", request)

        assert message.attributesMap.get("correlationId") == "corr-1234"
    }

    @Test
    void testCorrelationIdIsGeneratedWhenTheHeaderIsAbsent() {
        PubsubMessage first = buildMessage('{}', "testResult", HttpRequest.POST("/event/testResult", [:]))
        PubsubMessage second = buildMessage('{}', "testResult", HttpRequest.POST("/event/testResult", [:]))

        String generated = first.attributesMap.get("correlationId")
        assert UUID.fromString(generated).toString() == generated
        assert generated != second.attributesMap.get("correlationId")
    }

    @Test
    void testTenantOfTheAuthenticatedCallerIsForwardedOnTheMessage() {
        PubsubMessage message = buildMessage('{}', "testResult", requestAuthenticatedWithTenant("acme"))

        assert message.attributesMap.get("X-Tenant-ID") == "acme"
    }

    @Test
    void testNoTenantAttributeForAnUnauthenticatedCaller() {
        PubsubMessage message = buildMessage('{}', "testResult", HttpRequest.POST("/event/testResult", [:]))

        assert !message.attributesMap.containsKey("X-Tenant-ID")
    }

    @Test
    void testNoTenantAttributeWhenTheAuthenticationCarriesNoTenant() {
        PubsubMessage message = buildMessage('{}', "testResult", requestAuthenticatedWithTenant(null))

        assert !message.attributesMap.containsKey("X-Tenant-ID")
    }

    @Test
    void testCallerTokenIsCarriedOnTheMessageAlongsideTheTenant() {
        MutableHttpRequest<?> request = requestAuthenticatedWithTenant("acme")
                .header(SecureHttpClient.AUTHORIZATION, "Bearer caller-token")

        PubsubMessage message = buildMessage('{}', "testResult", request)

        assert message.attributesMap.get(SecureHttpClient.AUTHORIZATION) == "Bearer caller-token"
        assert message.attributesMap.get("X-Tenant-ID") == "acme"
    }

    private static PubsubMessage buildMessage(String json, String topic, HttpRequest<?> request) {
        PubSubEventService service = new PubSubEventService()
        service.topicElevationService = elevationService(false, { null })
        return service.createPubsubMessage(json, topic, request) as PubsubMessage
    }

    private static MutableHttpRequest<?> requestAuthenticatedWithTenant(String tenant) {
        Map<String, Object> attributes = tenant ? ["tenant": tenant as Object] : [:]
        ServerAuthentication authentication = new ServerAuthentication("caller", ["user"], attributes)
        MutableHttpRequest<?> request = HttpRequest.POST("/event/testResult", [:])
        request.setAttribute("micronaut.AUTHENTICATION", authentication)
        return request
    }

    private static Map buildAttributes(PubSubEventService service, String topic, HttpRequest<?> request) {
        return service.addToken(request, [:], topic) as Map
    }

    private static MutableHttpRequest<?> requestWithAuthorization(String value) {
        return HttpRequest.POST("/event/testResult", [:]).header(SecureHttpClient.AUTHORIZATION, value)
    }

    private static TopicElevationService elevationService(boolean elevated, Closure<String> mint) {
        return [
                requiresElevation: { String topic -> elevated },
                mintInternalToken: { String tenantId -> mint.call() },
                list             : { [] as List<ElevatedTopic> },
                create           : { ElevatedTopic t -> t },
                delete           : { String id -> null }
        ] as TopicElevationService
    }
}
