/*******************************************************************************
 * Copyright (c) 2026 Aleksandar Kurtakov and others.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.lemminx.extensions.maven.utils;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Records what a class logs, down to {@link Level#FINE}, so that a failing test
 * can tell why in its own message instead of leaving it to be found among the
 * whole build's output. Records below {@link Level#INFO} still do not reach the
 * console.
 */
public final class LogRecorder extends Handler implements AutoCloseable {

	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
			.withZone(ZoneOffset.UTC);

	// Held so that the logger, and the level set on it, are not garbage collected
	private final Logger logger;
	private final Level previousLevel;
	private final List<LogRecord> records = new CopyOnWriteArrayList<>();

	private LogRecorder(Logger logger) {
		this.logger = logger;
		this.previousLevel = logger.getLevel();
		setLevel(Level.FINE);
		logger.setLevel(Level.FINE);
		logger.addHandler(this);
	}

	public static LogRecorder record(Class<?> loggingClass) {
		return new LogRecorder(Logger.getLogger(loggingClass.getName()));
	}

	@Override
	public void publish(LogRecord logRecord) {
		if (isLoggable(logRecord)) {
			records.add(logRecord);
		}
	}

	/**
	 * Returns the recorded messages, one per line, for a failure message.
	 */
	public String describe() {
		if (records.isEmpty()) {
			return "\n" + logger.getName() + " logged nothing";
		}
		StringBuilder description = new StringBuilder("\n").append(logger.getName()).append(" logged (UTC):");
		records.forEach(logRecord -> description.append("\n  ").append(TIME.format(logRecord.getInstant()))
				.append(' ').append(logRecord.getLevel()).append(' ').append(logRecord.getMessage()));
		return description.toString();
	}

	@Override
	public void flush() {
	}

	@Override
	public void close() {
		logger.removeHandler(this);
		logger.setLevel(previousLevel);
	}
}
