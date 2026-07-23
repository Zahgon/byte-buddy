/*
 * Copyright 2014 - Present Rafael Winterhalter
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.bytebuddy.build;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An API that can be implemented by logging build systems to allow plugins to log information without depending on
 * a build system-specific logging API.
 */
public interface BuildLogger {

    /**
     * Returns {@code true} if the debug log level is enabled.
     *
     * @return {@code true} if the debug log level is enabled.
     */
    boolean isDebugEnabled();

    /**
     * Logs a message on the debug level.
     *
     * @param message The message to log.
     */
    void debug(String message);

    /**
     * Logs a message on the debug level.
     *
     * @param message   The message to log.
     * @param throwable A throwable that is attached to the message.
     */
    void debug(String message, Throwable throwable);

    /**
     * Returns {@code true} if the info log level is enabled.
     *
     * @return {@code true} if the info log level is enabled.
     */
    boolean isInfoEnabled();

    /**
     * Logs a message on the info level.
     *
     * @param message The message to log.
     */
    void info(String message);

    /**
     * Logs a message on the info level.
     *
     * @param message   The message to log.
     * @param throwable A throwable that is attached to the message.
     */
    void info(String message, Throwable throwable);

    /**
     * Returns {@code true} if the warn log level is enabled.
     *
     * @return {@code true} if the warn log level is enabled.
     */
    boolean isWarnEnabled();

    /**
     * Logs a message on the warn level.
     *
     * @param message The message to log.
     */
    void warn(String message);

    /**
     * Logs a message on the warn level.
     *
     * @param message   The message to log.
     * @param throwable A throwable that is attached to the message.
     */
    void warn(String message, Throwable throwable);

    /**
     * Returns {@code true} if the error log level is enabled.
     *
     * @return {@code true} if the error log level is enabled.
     */
    boolean isErrorEnabled();

    /**
     * Logs a message on the error level.
     *
     * @param message The message to log.
     */
    void error(String message);

    /**
     * Logs a message on the error level.
     *
     * @param message   The message to log.
     * @param throwable A throwable that is attached to the message.
     */
    void error(String message, Throwable throwable);

    /**
     * A non-operational build logger that discards all statements.
     */
    enum NoOp implements BuildLogger {

        /**
         * The singleton instance.
         */
        INSTANCE;

        public boolean isDebugEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInfoEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isWarnEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isErrorEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * An abstract adapter implementation for a build logger.
     */
    abstract class Adapter implements BuildLogger {

        public boolean isDebugEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInfoEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isWarnEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isErrorEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A build logger that writes all statements to a {@link PrintStream}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class StreamWriting implements BuildLogger {

        /**
         * The target for writing statements.
         */
        private final PrintStream printStream;

        /**
         * Creates a new stream writing build logger.
         *
         * @param printStream The target for writing statements.
         */
        public StreamWriting(PrintStream printStream) {
            this.printStream = printStream;
        }

        public static BuildLogger toSystemOut() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static BuildLogger toSystemError() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isDebugEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInfoEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isWarnEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isErrorEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A compound build logger.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Compound implements BuildLogger {

        /**
         * The build loggers to delegate to.
         */
        private final List<BuildLogger> buildLoggers;

        /**
         * Creates a new compound build logger.
         *
         * @param buildLogger The build loggers to delegate to.
         */
        public Compound(BuildLogger... buildLogger) {
            this(Arrays.asList(buildLogger));
        }

        /**
         * Creates a new compound build logger.
         *
         * @param buildLoggers The build loggers to delegate to.
         */
        public Compound(List<? extends BuildLogger> buildLoggers) {
            this.buildLoggers = new ArrayList<BuildLogger>();
            for (BuildLogger buildLogger : buildLoggers) {
                if (buildLogger instanceof Compound) {
                    this.buildLoggers.addAll(((Compound) buildLogger).buildLoggers);
                } else if (!(buildLogger instanceof NoOp)) {
                    this.buildLoggers.add(buildLogger);
                }
            }
        }

        public boolean isDebugEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInfoEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isWarnEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isErrorEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
