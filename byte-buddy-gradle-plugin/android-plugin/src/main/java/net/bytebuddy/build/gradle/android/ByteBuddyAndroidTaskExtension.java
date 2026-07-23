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
package net.bytebuddy.build.gradle.android;

import groovy.lang.Closure;
import net.bytebuddy.build.EntryPoint;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.gradle.api.Action;
import org.gradle.api.Project;
import org.gradle.api.file.FileCollection;
import java.util.ArrayList;
import java.util.List;

/**
 * A Byte Buddy task extension for Android.
 */
public class ByteBuddyAndroidTaskExtension {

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
     * The number of threads to use for transforming or {@code 0} if the transformation should be applied in the main thread.
     */
    private int threads;

    /**
     * A set of classes that is used for discovery of plugins.
     */
    @MaybeNull
    private FileCollection discoverySet;

    /**
     * Creates a new abstract Byte Buddy task extension.
     *
     * @param project The current Gradle project.
     */
    public ByteBuddyAndroidTaskExtension(Project project) {
        this.project = project;
        transformations = new ArrayList<Transformation>();
        entryPoint = new EntryPoint.Unvalidated(EntryPoint.Default.DECORATE);
        suffix = "";
        failOnLiveInitializer = true;
        warnOnEmptyTypeSet = true;
        failFast = true;
        discovery = Discovery.EMPTY;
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

    public int getThreads() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setThreads(int threads) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    public FileCollection getDiscoverySet() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setDiscoverySet(@MaybeNull FileCollection discoverySet) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void configure(ByteBuddyLocalClassesEnhancerTask task) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
