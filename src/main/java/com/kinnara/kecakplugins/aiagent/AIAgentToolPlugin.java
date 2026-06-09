package com.kinnara.kecakplugins.aiagent;

import EnhydraShark.App;
import com.kinnara.kecakplugins.aiagent.helper.ThinkingResult;
import com.kinnara.kecakplugins.aiagent.model.Gemini;
import org.joget.apps.app.dao.FormDefinitionDao;
import org.joget.apps.app.model.AppDefinition;
import org.joget.apps.app.model.FormDefinition;
import org.joget.apps.app.service.AppService;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.form.dao.FormDataDao;
import org.joget.apps.form.model.Form;
import org.joget.apps.form.model.FormRow;
import org.joget.apps.form.model.FormRowSet;
import org.joget.apps.form.service.FormService;
import org.joget.commons.util.LogUtil;
import org.joget.plugin.base.DefaultApplicationPlugin;
import org.joget.plugin.base.PluginManager;
import org.joget.workflow.model.WorkflowAssignment;
import org.joget.workflow.model.WorkflowProcess;
import org.joget.workflow.model.service.WorkflowManager;
import org.springframework.context.ApplicationContext;

import java.util.Map;
import java.util.ResourceBundle;

public class AIAgentToolPlugin extends DefaultApplicationPlugin {

    public final static String LABEL = "AI Agent Tool";

    @Override
    public String getName() {
        return LABEL;
    }

    @Override
    public String getVersion() {
        PluginManager pluginManager = (PluginManager) AppUtil.getApplicationContext().getBean("pluginManager");
        ResourceBundle resourceBundle = pluginManager.getPluginMessageBundle(getClassName(), "/messages/BuildNumber");
        String buildNumber = resourceBundle.getString("buildNumber");
        return buildNumber;
    }

    @Override
    public String getDescription() {
        return getClass().getPackage().getImplementationTitle();
    }

    @Override
    public Object execute(Map map) {
        //ambil record ID dari WorkflowManager lalu gunakan formdefid untuk menyimpan data response dari gemini ke form di field yang sudah di set di properties
        ApplicationContext applicationContext = AppUtil.getApplicationContext();
        WorkflowManager workflowManager = (WorkflowManager) applicationContext.getBean("workflowManager");
        WorkflowAssignment workflowAssignment = (WorkflowAssignment) map.get("workflowAssignment");
        WorkflowProcess runningProcess = workflowManager.getRunningProcessById(workflowAssignment.getProcessId());
        String recordId = runningProcess.getRecordId();
        
        LogUtil.info(getClassName(), "=== AIAgentToolPlugin Execute Started ===");
        if (workflowAssignment != null) {
            LogUtil.info(getClassName(), "Process ID: " + workflowAssignment.getProcessId() + " | Activity ID: " + workflowAssignment.getActivityId());
        }
        LogUtil.info(getClassName(), "Record ID: " + recordId);

        String notesFormDefId = getPropertyString("notesFormDefId");
        String field          = getPropertyString("field");
        String apiKey         = getPropertyString("apiKey");
        String systemPrompt   = getPropertyString("systemPrompt");
        String userPrompt     = getPropertyString("userPrompt");
        String model          = getPropertyString("model");
        String thinkingMode   = getPropertyString("thinkingMode");
        String thinkingBudget = getPropertyString("thinkingBudget");

        int budget = 0;
        if (thinkingBudget != null && !thinkingBudget.trim().isEmpty()) {
            try {
                budget = Integer.parseInt(thinkingBudget.trim());
            } catch (NumberFormatException e) {
                LogUtil.warn(getClassName(), "Invalid thinkingBudget format, using 0");
            }
        }
        GenAI genAI = GenAI.builder()
                .apiKey(apiKey)
                .model(model)
                .systemPrompt(systemPrompt)
                .thinkingMode(thinkingMode)
                .thinkingBudget(budget)
                .build();
        String response;

        LogUtil.info(getClassName(), "Sending request to Gemini for Record ID: " + recordId);

        if (!"false".equals(thinkingMode)) {
            ThinkingResult result = genAI.generateWithThinking(userPrompt);
            response = result.getAnswer();
            LogUtil.info(getClassName(), "response with thinking: " + response);
        } else {
            response = genAI.generate(userPrompt);
            LogUtil.info(getClassName(), "response: " + response);
        }

        LogUtil.info(getClassName(), "Saving to form (Record ID: " + recordId + ")");
        saveToFrom(notesFormDefId, recordId, field, response);
        LogUtil.info(getClassName(), "=== AIAgentToolPlugin Execute Finished ===");

        return null;
    }

    @Override
    public String getLabel() {
        return LABEL;
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getPropertyOptions() {
        return AppUtil.readPluginResource(this.getClass().getName(), "/properties/AIAgentToolPlugin.json");
    }

    private void saveToFrom(String formDefId, String recordId, String field, String value) {
        ApplicationContext appContext = AppUtil.getApplicationContext();
        AppDefinition appDefinition = AppUtil.getCurrentAppDefinition();

        FormService formService = (FormService) AppUtil.getApplicationContext().getBean("formService");
        FormDefinitionDao formDefinitionDao = (FormDefinitionDao) AppUtil.getApplicationContext().getBean("formDefinitionDao");
        FormDataDao formDataDao = (FormDataDao) appContext.getBean("formDataDao");

        FormDefinition formDefinition = formDefinitionDao.loadById(formDefId, appDefinition);

        Form form = new Form();

        if (formDefinition != null) {
            form = (Form) formService.createElementFromJson(formDefinition.getJson());
        }

        FormRow row = formDataDao.load(form, recordId);
        if (row == null) {
            row = new FormRow();
            row.setId(recordId);
        }

        row.setProperty(field, value);
        FormRowSet rowSet = new FormRowSet();
        rowSet.add(row);
        formDataDao.saveOrUpdate(form, rowSet);
    }
}
