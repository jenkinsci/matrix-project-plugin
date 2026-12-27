package hudson.matrix;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Actionable;
import java.util.Collection;
import java.util.Set;
import jenkins.model.Tab;
import jenkins.model.TransientActionFactory;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * The configurations of a {@link MatrixProject} or {@link MatrixBuild} on the new job and build pages.
 *
 * <p>The tab shows the same matrix as the classic pages: {@code ajaxMatrix.jelly} of its object, which it also
 * serves at {@code ajaxMatrix} for the automatic refresh. On the new build page, the matrix is also a card on the
 * Overview tab ({@code widget.jelly}). Like any {@link Tab}, it is not shown on the classic pages.
 */
@Restricted(NoExternalUse.class)
public abstract class ConfigurationsTab extends Tab {

    ConfigurationsTab(Actionable object) {
        super(object);
    }

    @Override
    public String getIconFileName() {
        return "symbol-grid-outline plugin-ionicons-api";
    }

    @Override
    public String getDisplayName() {
        return Messages.ConfigurationsTab_DisplayName();
    }

    @Override
    public String getUrlName() {
        return "configurations";
    }

    /** The configurations of a {@link MatrixProject}. */
    public static final class ForProject extends ConfigurationsTab {
        ForProject(MatrixProject project) {
            super(project);
        }
    }

    /** The configurations of a {@link MatrixBuild}. */
    public static final class ForBuild extends ConfigurationsTab {
        ForBuild(MatrixBuild build) {
            super(build);
        }
    }

    @Extension
    public static final class ProjectFactory extends TransientActionFactory<MatrixProject> {
        @Override
        public Class<MatrixProject> type() {
            return MatrixProject.class;
        }

        @Override
        public Class<ForProject> actionType() {
            return ForProject.class;
        }

        @NonNull
        @Override
        public Collection<ForProject> createFor(@NonNull MatrixProject target) {
            return Set.of(new ForProject(target));
        }
    }

    /** Shown before the tabs of other plugins, such as the test results, as the configurations make up the build. */
    @Extension(ordinal = 1)
    public static final class BuildFactory extends TransientActionFactory<MatrixBuild> {
        @Override
        public Class<MatrixBuild> type() {
            return MatrixBuild.class;
        }

        @Override
        public Class<ForBuild> actionType() {
            return ForBuild.class;
        }

        @NonNull
        @Override
        public Collection<ForBuild> createFor(@NonNull MatrixBuild target) {
            return Set.of(new ForBuild(target));
        }
    }
}
