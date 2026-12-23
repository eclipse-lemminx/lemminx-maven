/*******************************************************************************
 * Copyright (c) 2022, 2026 Red Hat Inc. and others.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.lemminx.extensions.maven.participants;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.model.Dependency;
import org.eclipse.aether.artifact.Artifact;
import org.eclipse.lemminx.extensions.maven.searcher.RemoteCentralRepositorySearcher;
import org.eclipse.lemminx.extensions.maven.utils.LogRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RemoteCentralRepoTest {
	private static RemoteCentralRepositorySearcher repoSearcher = new RemoteCentralRepositorySearcher();

	private LogRecorder searcherLog;

	@BeforeAll
	static void setup() {
		RemoteCentralRepositorySearcher.disableCentralSearch = false;
	}

	@BeforeEach
	void recordSearcherLog() {
		searcherLog = LogRecorder.record(RemoteCentralRepositorySearcher.class);
	}

	@AfterEach
	void stopRecordingSearcherLog() {
		searcherLog.close();
	}

	private static Dependency dependency(String groupId, String artifactId, String version) {
		Dependency dep = new Dependency();
		dep.setGroupId(groupId);
		dep.setArtifactId(artifactId);
		dep.setVersion(version);
		System.out.println("\nDep: " + dep.toString());
		return dep;
	}

	/**
	 * Runs the search, waiting for it when it is still in progress, and asserts
	 * that it found something. An empty result usually means that
	 * search.maven.org did not answer: the failure message tells, from what the
	 * searcher logged.
	 */
	@SuppressWarnings("unchecked")
	private <T> Collection<T> assertFound(String search, Dependency dep,
			Function<Dependency, Collection<T>> searcher) throws Exception {
		Collection<T> result = null;
		try {
			result = searcher.apply(dep);
		} catch (RemoteCentralRepositorySearcher.OngoingOperationException e) {
			CompletableFuture<?> future = e.getFuture();
			if (future != null) {
				result = (Collection<T>) future.get();
			}
		}
		String query = search + " for " + dep;
		assertNotNull(result, () -> query + " returned null" + searcherLog.describe());
		assertFalse(result.isEmpty(), () -> query + " found nothing" + searcherLog.describe());
		return result;
	}

	private static void printArtifacts(Collection<Artifact> artifactInfos) {
		artifactInfos.forEach(a -> {
			System.out.println("g: " + a.getGroupId() + ". a: " + a.getArtifactId() + ", v: " + a.getVersion());
		});
	}

	private static void printVersions(Collection<ArtifactVersion> artifactVersions) {
		artifactVersions.forEach(v -> {
			System.out.println("v: " + v.toString());
		});
	}

	private static void printGroupIds(Collection<String> artifactGroups) {
		artifactGroups.forEach(v -> {
			System.out.println("g: " + v.toString());
		});
	}

	@Test
	void testGetArtifacts() throws Exception {
		printArtifacts(assertFound("Artifact search", dependency(null, null, null), repoSearcher::getArtifacts));
		printArtifacts(assertFound("Artifact search", dependency("org.fujion.webjars", "webjar-angular", "13.1.1-1"),
				repoSearcher::getArtifacts));
	}

	@Test
	void testGetArtifactVersionss() throws Exception {
		Dependency dep = dependency("org.fujion.webjars", "webjar-angular", "1");
		Collection<ArtifactVersion> artifactVersions = assertFound("Artifact version search", dep,
				repoSearcher::getArtifactVersions);
		assertTrue(artifactVersions.size() > 1, () -> "Artifact version search for " + dep
				+ " found only " + artifactVersions + searcherLog.describe());
		printVersions(artifactVersions);
	}

	@Test
	void testGetGroupIdss() throws Exception {
		printGroupIds(assertFound("Group ID search", dependency("org.fujion", null, null), repoSearcher::getGroupIds));
		printGroupIds(assertFound("Group ID search", dependency("org.fuj*", null, null), repoSearcher::getGroupIds));
	}

	@Test
	void testGetPlugiArtifacts() throws Exception {
		printArtifacts(assertFound("Plugin artifact search", dependency(null, null, null),
				repoSearcher::getPluginArtifacts));
		printArtifacts(assertFound("Plugin artifact search", dependency("com.github.gianttreelp.proguardservicesmapper",
				"proguard-services-mapper-maven", "1.0"), repoSearcher::getPluginArtifacts));
	}

	@Test
	void testGetPluginArtifactVersionss() throws Exception {
		printVersions(assertFound("Plugin artifact version search", dependency(
				"com.github.gianttreelp.proguardservicesmapper", "proguard-services-mapper-maven", "1"),
				repoSearcher::getPluginArtifactVersions));
	}

	@Test
	void testGetPluginGroupIdss() throws Exception {
		printGroupIds(assertFound("Plugin group ID search",
				dependency("com.github.gianttreelp.proguardservicesmapper", null, null),
				repoSearcher::getPluginGroupIds));
		printGroupIds(assertFound("Plugin group ID search", dependency("com.github.giant*", null, null),
				repoSearcher::getPluginGroupIds));
	}
}
