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
package net.bytebuddy.build.maven;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.utility.nullability.MaybeNull;

/**
 * An configuration of a Maven coordinate.
 */
@SuppressFBWarnings(value = "UWF_UNWRITTEN_PUBLIC_OR_PROTECTED_FIELD", justification = "Written to by Maven")
public class CoordinateConfiguration {

    /**
     * The group id of the project containing the plugin type or {@code null} if the current project's group id should be used.
     */
    @MaybeNull
    protected String groupId;

    /**
     * The artifact id of the project containing the plugin type or {@code null} if the current project's artifact id should be used.
     */
    @MaybeNull
    protected String artifactId;

    /**
     * The version of the project containing the plugin type or {@code null} if the current project's version should be used.
     */
    @MaybeNull
    protected String version;

    /**
     * The version of the project containing the plugin type or {@code null} if the current project's packaging should be used.
     */
    @MaybeNull
    protected String packaging;

    protected String getGroupId(String groupId) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected String getArtifactId(String artifactId) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected String getVersion(String version) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected String getPackaging(String packaging) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected MavenCoordinate asCoordinate(String groupId, String artifactId, String version, String packaging) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
