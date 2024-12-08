package qa.common.testrail;

import java.io.FileInputStream;
import java.util.Properties;

public class MavenUtils {

    public static String getEmail() {
        return getParameter("mvn.thirdparty.email");
    }

    public static String getPassword() {
        return getParameter("mvn.thirdparty.pwd");
    }

    public static boolean getIsCreateTestRun() {
        return Boolean.parseBoolean(getParameter("mvn.testRail.isCreateTestRun"));
    }

    public static int getSuiteId() {
        return Integer.parseInt(getParameter("mvn.testRail.suiteId"));
    }

    public static int getProjectId() {
        return Integer.parseInt(getParameter("mvn.testRail.projectId"));
    }

    public static String getRunName() {
        return getParameter("mvn.testRail.runName");
    }

    public static String getClientSecretOauth() {
        return getParameter("mvn.oauth.clientsecret");
    }

    public static Integer getClientID() {
        return Integer.valueOf(getParameter("mvn.oauth.clientid"));
    }

    public static String getOauthUrl() {
        return getParameter("mvn.oauth.url");
    }

    public static String getSlackChannel() {
        return getParameter("mvn.report.slackChannelId");
    }

    public static String getSlackTagText() {
        return getParameter("mvn.report.slackTagText");
    }

    public static String getAbTowerToken() {
        return getParameter("mvn.abtower.token");
    }

    public static String getAbTowerUrl() {
        return getParameter("mvn.abtower.url");
    }

    public static String getAbTowerLapId() {
        return getParameter("mvn.abtower.lapId");
    }

    public static String getAbTowerExperimentUid() {
        return getParameter("mvn.abtower.experimentUid");
    }

    public static String getAbTowerBranchUid() {
        return getParameter("mvn.abtower.branchUid");

    }

    public static String getAbTowerEventName() {
        return getParameter("mvn.abtower.eventName");

    }

    // ------------------------------- converter properties -------------------------------
    public static String getConverterBaseUrl() {
        return getParameter("mvn.converter.base.url");
    }

    private static String getParameter(String propName) {
        String system = System.getProperty(propName);
        if (system == null) {
            system = getProperties().getProperty(propName);
            try {
                System.setProperty(propName, system);
            } catch (NullPointerException e) {

            }
        }
        return system;
    }

    private static Properties getProperties() {
        Properties properties = new Properties();
        String file;
        try {
            file = MavenUtils.class.getClassLoader().getResource("test_parameters.properties").getFile();
            properties.load(new FileInputStream(file));
        } catch (Exception e) {
            throw new RuntimeException("Cannot find properties file: test_parameters.properties", e);
        }
        return properties;
    }

}
