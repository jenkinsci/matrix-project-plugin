package hudson.matrix;

import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.User;
import hudson.tasks.junit.JUnitResultArchiver;
import jenkins.model.experimentalflags.UserExperimentalFlagsProperty;
import org.htmlunit.Page;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TestBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import java.util.List;
import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

/**
 * The configurations of a matrix project and build on the new job and build pages, and on the classic pages.
 * On the new pages, the matrix is shown in its own tab (and on the build page, its own card) and not in the "Legacy" card.
 */
@WithJenkins
class ConfigurationsTabTest {

    private JenkinsRule j;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        User.getById("classic", true);
        User.getById("alice", true)
                .addProperty(new UserExperimentalFlagsProperty(Map.of(
                        "new-job-page.flag", "true",
                        "new-build-page.flag", "true")));
    }

    @Test
    void newJobPageShowsConfigurationsInTab() throws Exception {
        MatrixProject p = createProjectWithTestResults();
        j.buildAndAssertSuccess(p);

        try (JenkinsRule.WebClient wc = webClient("alice")) {
            HtmlPage page = wc.goTo(p.getUrl());
            assertThat(page.querySelector("#matrix"), nullValue());
            assertThat(page.asNormalizedText(), not(containsString("Latest Test Result")));
            assertThat(page.querySelector(".app-build-bar__tabs a[href$='/configurations']"), notNullValue());

            HtmlPage tab = wc.goTo(p.getUrl() + "configurations/");
            assertThat(tab.querySelector("#matrix"), notNullValue());
            assertLinksTo(tab, p.getItem("X=a"));
            assertLinksTo(wc.goTo(p.getUrl() + "configurations/ajaxMatrix"), p.getItem("X=b"));
        }
    }

    @Test
    void classicJobPageShowsConfigurations() throws Exception {
        MatrixProject p = createProjectWithTestResults();
        j.buildAndAssertSuccess(p);

        try (JenkinsRule.WebClient wc = webClient("classic")) {
            HtmlPage page = wc.goTo(p.getUrl());
            assertThat(page.querySelector("#matrix"), notNullValue());
            assertThat(page.asNormalizedText(), containsString("Latest Test Result"));
            assertThat(page.querySelector("a[href$='configurations']"), nullValue());
        }
    }

    @Test
    void newBuildPageShowsConfigurationsInCardAndTab() throws Exception {
        MatrixProject p = createProjectWithTestResults();
        MatrixBuild b = j.buildAndAssertSuccess(p);

        try (JenkinsRule.WebClient wc = webClient("alice")) {
            HtmlPage page = wc.goTo(b.getUrl());
            assertThat(page.querySelectorAll("#matrix"), hasSize(1));
            List<DomNode> cards = cards(page, "Configurations");
            assertThat(cards, hasSize(1));
            assertThat(cards.get(0).querySelector("#matrix"), notNullValue());
            assertLinksTo(page, b.getExactRun(Combination.fromString("X=a")));
            assertThat(page.querySelector(".app-build-bar__tabs a[href$='/configurations']"), notNullValue());

            HtmlPage tab = wc.goTo(b.getUrl() + "configurations/");
            assertThat(tab.querySelector("#matrix"), notNullValue());
            assertLinksTo(tab, b.getExactRun(Combination.fromString("X=b")));
            assertLinksTo(wc.goTo(b.getUrl() + "configurations/ajaxMatrix"), b.getExactRun(Combination.fromString("X=a")));
        }
    }

    @Test
    void classicBuildPageShowsConfigurations() throws Exception {
        MatrixProject p = createProjectWithTestResults();
        MatrixBuild b = j.buildAndAssertSuccess(p);

        try (JenkinsRule.WebClient wc = webClient("classic")) {
            HtmlPage page = wc.goTo(b.getUrl());
            assertThat(page.querySelector("#matrix"), notNullValue());
            assertThat(page.querySelector("a[href$='configurations']"), nullValue());
        }
    }

    private MatrixProject createProjectWithTestResults() throws Exception {
        MatrixProject p = j.createProject(MatrixProject.class);
        p.setAxes(new AxisList(new TextAxis("X", "a", "b")));
        p.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws java.io.IOException, InterruptedException {
                build.getWorkspace()
                        .child("results.xml")
                        .write("<testsuite name='s'><testcase classname='c' name='t'/></testsuite>", "UTF-8");
                return true;
            }
        });
        p.getPublishersList().add(new JUnitResultArchiver("results.xml"));
        return p;
    }

    private JenkinsRule.WebClient webClient(String user) throws Exception {
        return j.createWebClient().withJavaScriptEnabled(false).login(user);
    }

    private void assertLinksTo(Page page, Object target) {
        String url = j.contextPath + "/" + (target instanceof MatrixRun r ? r.getUrl() : ((MatrixConfiguration) target).getUrl());
        assertThat(page.getWebResponse().getContentAsString(), containsString("href=\"" + url + "\""));
    }

    private static List<DomNode> cards(HtmlPage page, String title) {
        return page.querySelectorAll(".jenkins-card").stream()
                .filter(card -> card.querySelector(".jenkins-card__title").getTextContent().strip().equals(title))
                .toList();
    }
}
