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
package net.bytebuddy.build.gradle;

import net.bytebuddy.utility.nullability.MaybeNull;
import org.gradle.api.Action;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.execution.TaskExecutionGraph;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Determines what tasks are considered for resolving compile task dependencies. If a compile task is a
 * direct dependency within several modules, it might be necessary to inspect a larger section of the
 * dependency graph. This is however not always legal depending on the configuration.
 */
public enum Adjustment {

    /**
     * Resolves all tasks recursively with basis on the root project.
     */
    FULL {

        @Override
        protected Iterable<Task> resolve(Project project, TaskExecutionGraph graph) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
    ,
    /**
     * Resolves all tasks recursively with basis on the compile task's project, including its subprojects.
     */
    SUB {

        @Override
        protected Iterable<Task> resolve(Project project, TaskExecutionGraph graph) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
    ,
    /**
     * Resolves only tasks declared by the compile task's project, excluding its subprojects.
     */
    SELF {

        @Override
        protected Iterable<Task> resolve(Project project, TaskExecutionGraph graph) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
    ,
    /**
     * Resolves only active tasks of the current execution as determined by the {@link TaskExecutionGraph}.
     */
    ACTIVE {

        @Override
        protected Iterable<Task> resolve(Project project, TaskExecutionGraph graph) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
    ,
    /**
     * Does not resolve any tasks.
     */
    NONE {

        @Override
        protected Iterable<Task> resolve(Project project, TaskExecutionGraph graph) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
    ;

    /**
     * Resolves the task dependencies per project.
     *
     * @param project The project of the compile task.
     * @param graph   The task execution graph.
     * @return An iterable of all tasks to adjust.
     */
    protected abstract Iterable<Task> resolve(Project project, TaskExecutionGraph graph);

    /**
     * An error handler to react on failures to adjust the task graph.
     */
    public enum ErrorHandler {

        /**
         * An error handler that fails the build with the original exception upon an adjustment error.
         */
        FAIL {

            @Override
            protected void apply(Project project, String name, Task task, RuntimeException exception) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * An error handler that logs a warning upon an adjustment error.
         */
        WARN {

            @Override
            protected void apply(Project project, String name, Task task, RuntimeException exception) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * An error handler that ignores any adjustment errors.
         */
        IGNORE {

            @Override
            protected void apply(Project project, String name, Task task, RuntimeException exception) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        /**
         * Applies this handler upon an exception caused by an adjustment.
         *
         * @param project   The project that applies the Byte Buddy task.
         * @param name      The name of the Byte Buddy task.
         * @param task      The task being adjusted or being investigated for adjustment.
         * @param exception The exception that was yielded during adjustment.
         */
        protected abstract void apply(Project project, String name, Task task, RuntimeException exception);
    }

    /**
     * An {@link Iterable} that concatenates multiple iterables of {@link Task}s.
     */
    protected static class CompoundIterable implements Iterable<Task> {

        /**
         * The iterables to consider.
         */
        private final Collection<? extends Iterable<? extends Task>> iterables;

        /**
         * Creates a compound iterable.
         *
         * @param iterables The iterables to consider.
         */
        protected CompoundIterable(Collection<? extends Iterable<? extends Task>> iterables) {
            this.iterables = iterables;
        }

        public Iterator<Task> iterator() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * An {@link Iterator} that concatenates multiple iterables of {@link Task}s.
         */
        protected static class CompoundIterator implements Iterator<Task> {

            /**
             * The current iterator or {@code null} if no such iterator is defined.
             */
            @MaybeNull
            private Iterator<? extends Task> current;

            /**
             * A backlog of iterables to still consider.
             */
            private final List<Iterable<? extends Task>> backlog;

            /**
             * Creates a compound iterator.
             *
             * @param iterables The iterables to consider.
             */
            protected CompoundIterator(List<Iterable<? extends Task>> iterables) {
                backlog = iterables;
                forward();
            }

            public boolean hasNext() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Task next() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Forwards the iterator to the next relevant iterable.
             */
            private void forward() {
                while ((current == null || !current.hasNext()) && !backlog.isEmpty()) {
                    current = backlog.remove(0).iterator();
                }
            }

            public void remove() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A non-operational post processor.
     */
    protected enum NoOpPostProcessor implements Action<Task> {

        /**
         * The singleton instance.
         */
        INSTANCE;

        public void execute(Task task) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
