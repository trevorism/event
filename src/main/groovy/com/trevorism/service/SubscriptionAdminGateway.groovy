package com.trevorism.service

import com.google.iam.v1.GetIamPolicyRequest
import com.google.iam.v1.Policy
import com.google.iam.v1.SetIamPolicyRequest
import com.google.pubsub.v1.ListSubscriptionsRequest
import com.google.pubsub.v1.Subscription

interface SubscriptionAdminGateway {

    Iterable<Subscription> listSubscriptions(ListSubscriptionsRequest listSubscriptionsRequest)

    Subscription getSubscription(String subscriptionName)

    Subscription createSubscription(Subscription subscription)

    void deleteSubscription(String subscriptionName)

    Policy getIamPolicy(GetIamPolicyRequest getIamPolicyRequest)

    Policy setIamPolicy(SetIamPolicyRequest setIamPolicyRequest)
}
