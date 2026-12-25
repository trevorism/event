package com.trevorism.service

import com.google.cloud.pubsub.v1.SubscriptionAdminClient
import com.google.iam.v1.GetIamPolicyRequest
import com.google.iam.v1.Policy
import com.google.iam.v1.SetIamPolicyRequest
import com.google.pubsub.v1.ListSubscriptionsRequest
import com.google.pubsub.v1.Subscription
import groovy.transform.TypeChecked

@TypeChecked
@jakarta.inject.Singleton
class PubSubSubscriptionAdminGateway implements SubscriptionAdminGateway {

    private SubscriptionAdminClient subscriptionAdminClient = SubscriptionAdminClient.create()

    @Override
    Iterable<Subscription> listSubscriptions(ListSubscriptionsRequest listSubscriptionsRequest) {
        return subscriptionAdminClient.listSubscriptions(listSubscriptionsRequest).iterateAll()
    }

    @Override
    Subscription getSubscription(String subscriptionName) {
        return subscriptionAdminClient.getSubscription(subscriptionName)
    }

    @Override
    Subscription createSubscription(Subscription subscription) {
        return subscriptionAdminClient.createSubscription(subscription)
    }

    @Override
    void deleteSubscription(String subscriptionName) {
        subscriptionAdminClient.deleteSubscription(subscriptionName)
    }

    @Override
    Policy getIamPolicy(GetIamPolicyRequest getIamPolicyRequest) {
        return subscriptionAdminClient.getIamPolicy(getIamPolicyRequest)
    }

    @Override
    Policy setIamPolicy(SetIamPolicyRequest setIamPolicyRequest) {
        return subscriptionAdminClient.setIamPolicy(setIamPolicyRequest)
    }
}
