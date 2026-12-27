/*
 * Copyright 2026 Red Hat, Inc. and/or its affiliates
 * and other contributors as indicated by the @author tags.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.keycloak.models.sessions.infinispan;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;

import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserProvider;
import org.keycloak.models.sessions.infinispan.entities.RemoteUserSessionEntity;
import org.keycloak.models.sessions.infinispan.entities.UserSessionEntity;
import org.keycloak.models.sessions.infinispan.util.SessionExpirationPredicates;

import org.junit.Assert;
import org.junit.Test;

/**
 * Regression tests for missing user sessions in read-only streams, for example when a client
 * session exists without a corresponding user session. Such entities must yield an empty stream
 * instead of failing while fetching client sessions for an empty set of user session IDs.
 */
public class ImmutableSessionTest {

    @Test
    public void testRemoteCopyOfEmptyEntityList() {
        var result = ImmutableSession.copyOf(session(), List.<RemoteUserSessionEntity>of(), expiration(), null, 10);

        Assert.assertEquals(0, result.count());
    }

    @Test
    public void testRemoteCopyOfOnlyMissingEntities() {
        var result = ImmutableSession.copyOf(session(),
                Collections.<RemoteUserSessionEntity>singletonList(null), expiration(), null, 10);

        Assert.assertEquals(0, result.count());
    }

    @Test
    public void testEmbeddedCopyOfEmptyEntityList() {
        var result = ImmutableSession.copyOf(session(), List.<UserSessionEntity>of(), expiration(), null);

        Assert.assertEquals(0, result.count());
    }

    @Test
    public void testEmbeddedCopyOfOnlyMissingEntities() {
        var result = ImmutableSession.copyOf(session(),
                Collections.<UserSessionEntity>singletonList(null), expiration(), null);

        Assert.assertEquals(0, result.count());
    }

    private static SessionExpirationPredicates expiration() {
        return new SessionExpirationPredicates(realm(), false, System.currentTimeMillis());
    }

    private static RealmModel realm() {
        return (RealmModel) Proxy.newProxyInstance(ImmutableSessionTest.class.getClassLoader(),
                new Class[]{RealmModel.class}, (proxy, method, args) -> {
                    if ("getId".equals(method.getName())) {
                        return "test-realm";
                    }
                    throw new UnsupportedOperationException("Realm method not supported: " + method.getName());
                });
    }

    private static KeycloakSession session() {
        var users = (UserProvider) Proxy.newProxyInstance(ImmutableSessionTest.class.getClassLoader(),
                new Class[]{UserProvider.class}, (proxy, method, args) -> {
                    throw new UnsupportedOperationException("User method not supported: " + method.getName());
                });
        return (KeycloakSession) Proxy.newProxyInstance(ImmutableSessionTest.class.getClassLoader(),
                new Class[]{KeycloakSession.class}, (proxy, method, args) -> {
                    if ("users".equals(method.getName())) {
                        return users;
                    }
                    throw new UnsupportedOperationException("Session method not supported: " + method.getName());
                });
    }
}
