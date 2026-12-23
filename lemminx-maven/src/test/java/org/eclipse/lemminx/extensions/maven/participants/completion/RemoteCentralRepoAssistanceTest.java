/*******************************************************************************
 * Copyright (c) 2022 Red Hat Inc. and others.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.lemminx.extensions.maven.participants.completion;

import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.extensions.maven.MavenLanguageService;
import org.eclipse.lemminx.extensions.maven.searcher.RemoteCentralRepositorySearcher;
import org.eclipse.lemminx.extensions.maven.utils.LogRecorder;
import org.eclipse.lemminx.extensions.maven.utils.MavenLemminxTestsUtils;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.Position;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class RemoteCentralRepoAssistanceTest {

	// How long a completion may take to offer the expected item. The tests' own
	// timeout is only a backstop for a completion request that never returns, so
	// that a slow search fails with a message telling why.
	private static final long COMPLETION_DEADLINE = 15000; // Milliseconds
	private static final long TEST_TIMEOUT = 30000; // Milliseconds

	private XMLLanguageService languageService;

	private LogRecorder searcherLog;

	@BeforeAll
	static void setup() {
		RemoteCentralRepositorySearcher.disableCentralSearch = false;
	}

	@BeforeEach
	public void setUp() throws IOException {
		searcherLog = LogRecorder.record(RemoteCentralRepositorySearcher.class);
		languageService = new MavenLanguageService();
	}

	@AfterEach
	public void tearDown() throws InterruptedException, ExecutionException {
		languageService.dispose();
		languageService = null;
		searcherLog.close();
	}

	private DOMDocument createDOMDocument(String path) throws IOException, URISyntaxException {
		Properties props = new Properties();
		String remoteRepoURL = System.getProperty("remoteRepoURL");
		if (remoteRepoURL != null) {
			props.put("remoteRepoURL", remoteRepoURL.replace('\\', '/'));
		}
		return MavenLemminxTestsUtils.createDOMDocument(path, props, languageService);
	}

	private void loopUntilCompletionItemFound(DOMDocument document, Position position, String expectedLabel)
			throws InterruptedException {
		final SharedSettings settings = new SharedSettings();
		long start = System.currentTimeMillis();
		int requests = 0;
		List<CompletionItem> items = Collections.emptyList();
		do {
			items = languageService.doComplete(document, position, settings).getItems();
			requests++;
			if (items.stream().map(CompletionItem::getLabel)
					.map(l-> {
							int index = l.lastIndexOf(':');
							return index >= 0 ? l.substring(0, index) : l;
						})
					.anyMatch(expectedLabel::startsWith)) {
				return;
			}
			Thread.sleep(500);
		} while (System.currentTimeMillis() - start < COMPLETION_DEADLINE);
		List<String> labels = items.stream().map(CompletionItem::getLabel).toList();
		fail("No completion item matching '" + expectedLabel + "' within " + COMPLETION_DEADLINE + " ms ("
				+ requests + " completion requests). The last one offered " + labels.size() + " items"
				+ (labels.isEmpty() ? "" : ": " + labels.subList(0, Math.min(labels.size(), 20)))
				+ searcherLog.describe());
	}

	@Test
	@Timeout(value = TEST_TIMEOUT, unit = TimeUnit.MILLISECONDS)
	void testRemoteCentralGroupIdCompletion()
			throws IOException, InterruptedException, ExecutionException, URISyntaxException {
		loopUntilCompletionItemFound(createDOMDocument("/pom-remote-central-groupId-complete.xml"), //
				new Position(11, 33), "org.fujion.webjars");
		// fails with the reason when the item is not offered in time
	}

	@Test
	@Timeout(value = TEST_TIMEOUT, unit = TimeUnit.MILLISECONDS)
	void testRemoteCentralArtifactIdCompletion()
			throws IOException, InterruptedException, ExecutionException, URISyntaxException {
		loopUntilCompletionItemFound(createDOMDocument("/pom-remote-central-artifactId-complete.xml"), //
				new Position(12, 24), "webjar-angular - org.fujion.webjars:webjar-angular:");
		// fails with the reason when the item is not offered in time
	}

	@Test
	@Timeout(value = TEST_TIMEOUT, unit = TimeUnit.MILLISECONDS)
	void testRemoteCentralVersionCompletion()
			throws IOException, InterruptedException, ExecutionException, URISyntaxException {
		loopUntilCompletionItemFound(createDOMDocument("/pom-remote-central-version-complete.xml"), //
				new Position(13, 21), "13.1.1-1");
		// fails with the reason when the item is not offered in time
	}

	@Test
	@Timeout(value = TEST_TIMEOUT, unit = TimeUnit.MILLISECONDS)
	void testRemoteCentralPluginGroupIdCompletion()
			throws IOException, InterruptedException, ExecutionException, URISyntaxException {
		loopUntilCompletionItemFound(createDOMDocument("/pom-remote-central-plugin-groupId-complete.xml"), //
				new Position(12, 45), "com.github.gianttreelp.proguardservicesmapper");
		// fails with the reason when the item is not offered in time
	}

	@Test
	@Timeout(value = TEST_TIMEOUT, unit = TimeUnit.MILLISECONDS)
	void testRemoteCentralPluginArtifactIdCompletion()
			throws IOException, InterruptedException, ExecutionException, URISyntaxException {
		loopUntilCompletionItemFound(createDOMDocument("/pom-remote-central-plugin-artifactId-complete.xml"), //
				new Position(13, 24), "proguard-services-mapper-maven - com.github.gianttreelp.proguardservicesmapper:proguard-services-mapper-maven:");
		// fails with the reason when the item is not offered in time
	}

	@Test
	@Timeout(value = TEST_TIMEOUT, unit = TimeUnit.MILLISECONDS)
	void testRemoteCentralPluginVersionCompletion()
			throws IOException, InterruptedException, ExecutionException, URISyntaxException {
		loopUntilCompletionItemFound(createDOMDocument("/pom-remote-central-plugin-version-complete.xml"), //
				new Position(14, 21), "1.0");
		// fails with the reason when the item is not offered in time
	}
}
