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

import groovy.lang.Closure;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.EntryPoint;
import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.nullability.UnknownNull;
import org.gradle.api.Action;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.file.FileCollection;
import java.util.ArrayList;
import java.util.List;

/**
 * An abstract Byte Buddy task extension.
 *
 * @param <T> The type of the task this extension represents.
 */
public abstract class AbstractByteBuddyTaskExtension<T extends AbstractByteBuddyTask> {

    /**
     * The current Gradle project.
     */
    private final Project project;

    /**
     * The transformations to apply.
     */
    private final List<Transformation> transformations;

    /**
     * The entry point to use.
     */
    private EntryPoint entryPoint;

    /**
     * The suffix to use for rebased methods or the empty string if a random suffix should be used.
     */
    private String suffix;

    /**
     * {@code true} if the transformation should fail if a live initializer is used.
     */
    private boolean failOnLiveInitializer;

    /**
     * {@code true} if a warning should be issued for an empty type set.
     */
    private boolean warnOnEmptyTypeSet;

    /**
     * {@code true} if the transformation should fail fast.
     */
    private boolean failFast;

    /**
     * {@code true} if extended parsing should be used.
     */
    private boolean extendedParsing;

    /**
     * Determines if the build should discover Byte Buddy build plugins on this Maven plugin's class loader.
     * Discovered plugins are stored by their name in the <i>/META-INF/net.bytebuddy/build.plugins</i> file
     * where each line contains the fully qualified class name. Discovered plugins are not provided with any
     * explicit constructor arguments.
     */
    private Discovery discovery;

    /**
     * Determines what tasks are considered when adjusting the task dependency graph to include the Byte Buddy task.
     * By default, only the altered task's project's task is considered but the adjustment can include subprojects or
     * the entire project graph. Note that it might not always be legal to resolve such recursive dependencies.
     */
    private Adjustment adjustment;

    /**
     * Determines the reaction upon a failed task dependency resolution.
     */
    private Adjustment.ErrorHandler adjustmentErrorHandler;

    /**
     * The adjustment post processor that is applied after the graph dependencies are is resolved.
     */
    private Action<Task> adjustmentPostProcessor;

    /**
     * The number of threads to use for transforming or {@code 0} if the transformation should be applied in the main thread.
     */
    private int threads;

    /**
     * If {@code true}, task dependencies are only adjusted when the task graph is fully resolved.
     */
    private boolean lazy;

    /**
     * The class file version to use for creating auxiliary types or {@code null} if the
     * version is determined implicitly.
     */
    @MaybeNull
    private ClassFileVersion classFileVersion;

    /**
     * The class file version to use for resolving multi-release jar files or {@code null} if
     * {@link #classFileVersion} or the implicit version should be used.
     */
    @MaybeNull
    private ClassFileVersion multiReleaseClassFileVersion;

    /**
     * Creates a new abstract Byte Buddy task extension.
     *
     * @param project The current Gradle project.
     */
    protected AbstractByteBuddyTaskExtension(@UnknownNull Project project) {
        this.project = project;
        transformations = new ArrayList<Transformation>();
        entryPoint = EntryPoint.Default.REBASE;
        suffix = "";
        failOnLiveInitializer = true;
        warnOnEmptyTypeSet = true;
        failFast = true;
        discovery = Discovery.EMPTY;
        adjustment = Adjustment.FULL;
        adjustmentErrorHandler = Adjustment.ErrorHandler.WARN;
        adjustmentPostProcessor = Adjustment.NoOpPostProcessor.INSTANCE;
    }

    public List<Transformation> getTransformations() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void transformation(Closure<Transformation> closure) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void transformation(Action<Transformation> action) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EntryPoint getEntryPoint() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setEntryPoint(EntryPoint entryPoint) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public String getSuffix() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setSuffix(String suffix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isFailOnLiveInitializer() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setFailOnLiveInitializer(boolean failOnLiveInitializer) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isWarnOnEmptyTypeSet() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setWarnOnEmptyTypeSet(boolean warnOnEmptyTypeSet) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isFailFast() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setFailFast(boolean failFast) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isExtendedParsing() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setExtendedParsing(boolean extendedParsing) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public Discovery getDiscovery() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setDiscovery(Discovery discovery) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public Adjustment getAdjustment() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setAdjustment(Adjustment adjustment) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public Adjustment.ErrorHandler getAdjustmentErrorHandler() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setAdjustmentErrorHandler(Adjustment.ErrorHandler adjustmentErrorHandler) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public Action<Task> getAdjustmentPostProcessor() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setAdjustmentPostProcessor(Action<Task> adjustmentPostProcessor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public int getThreads() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setThreads(int threads) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isLazy() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setLazy(boolean lazy) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    public ClassFileVersion getClassFileVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setClassFileVersion(@MaybeNull ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    public ClassFileVersion getMultiReleaseClassFileVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setMultiReleaseClassFileVersion(@MaybeNull ClassFileVersion multiReleaseClassFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void resolve(JavaVersion version) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Returns {@code true} if this extension defines an empty discovery.
     *
     * @return {@code true} if this extension defines an empty discovery.
     */
    protected abstract boolean isEmptyDiscovery();

    /**
     * Applies any extension-specific properties.
     *
     * @param task The task to configure.
     */
    protected abstract void doConfigure(T task);

    protected void configure(T task) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Defines the discovery set to use.
     *
     * @param fileCollection The file collection that represents the discovery set.
     */
    protected abstract void discoverySet(FileCollection fileCollection);

    /**
     * Returns the type of the Byte Buddy task.
     *
     * @return The type of the Byte Buddy task.
     */
    protected abstract Class<? extends T> toType();
}
