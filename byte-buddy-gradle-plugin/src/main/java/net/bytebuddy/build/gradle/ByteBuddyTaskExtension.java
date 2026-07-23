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
import net.bytebuddy.utility.nullability.UnknownNull;
import org.gradle.api.Project;
import org.gradle.api.file.FileCollection;
import javax.inject.Inject;

/**
 * A Byte Buddy task extension.
 */
public class ByteBuddyTaskExtension extends AbstractByteBuddyTaskExtension<ByteBuddyTask> {

    /**
     * The incremental builder to apply or {@code null} if no incremental build should be applied.
     */
    @MaybeNull
    private IncrementalResolver incrementalResolver;

    /**
     * {@code true} if the class path is considered to be incremental.
     */
    private boolean incrementalClassPath;

    /**
     * A set of classes that is used for discovery of plugins.
     */
    @MaybeNull
    private FileCollection discoverySet;

    /**
     * Creates a new Byte Buddy task extension.
     *
     * @param project The current Gradle project.
     */
    @Inject
    public ByteBuddyTaskExtension(@UnknownNull Project project) {
        super(project);
        incrementalResolver = IncrementalResolver.ForChangedFiles.INSTANCE;
    }

    @MaybeNull
    public IncrementalResolver getIncrementalResolver() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setIncrementalResolver(@MaybeNull IncrementalResolver incrementalResolver) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isIncrementalClassPath() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setIncrementalClassPath(boolean incrementalClassPath) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    public FileCollection getDiscoverySet() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setDiscoverySet(@MaybeNull FileCollection discoverySet) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected boolean isEmptyDiscovery() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected void doConfigure(ByteBuddyTask task) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected void discoverySet(FileCollection fileCollection) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected Class<? extends ByteBuddyTask> toType() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
