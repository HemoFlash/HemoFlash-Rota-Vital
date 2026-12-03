package com.rotavital.tuguy.contextos.alocacao.bdd;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.ConfigurationParameter;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

@Suite
@IncludeEngines("cucumber")
@SelectPackages("features.alocacao")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME,
        value = "com.rotavital.tuguy.contextos.alocacao.bdd")
public class RunCucumberTest {
}
