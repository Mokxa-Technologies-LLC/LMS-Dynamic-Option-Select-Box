package org.joget.marketplace;

import java.io.IOException;
import java.util.*;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletResponse;

import com.google.gson.JsonElement;
import org.joget.apps.app.dao.DatalistDefinitionDao;
import org.joget.apps.app.model.DatalistDefinition;
import org.joget.apps.datalist.model.DataListBinder;
import org.joget.apps.datalist.model.DataListCollection;
import org.joget.apps.datalist.model.DataListFilterQueryObject;
import org.joget.apps.datalist.service.DataListService;
import org.joget.apps.form.dao.FormDataDao;
import org.joget.apps.form.lib.SelectBox;
import org.joget.apps.form.model.Element;
import org.joget.apps.form.model.FormBuilderPalette;
import org.joget.apps.form.model.FormBuilderPaletteElement;
import org.joget.apps.form.model.FormReferenceDataRetriever;
import org.joget.plugin.base.PluginWebSupport;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;

import javax.servlet.http.HttpServletRequest;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang.StringEscapeUtils;
import org.joget.apps.app.dao.FormDefinitionDao;
import org.joget.apps.app.model.AppDefinition;
import org.joget.apps.app.model.FormDefinition;
import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppService;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.datalist.model.DataList;
import org.joget.apps.form.model.Form;
import org.joget.apps.form.model.FormBinder;
import org.joget.apps.form.model.FormData;
import org.joget.apps.form.model.FormRow;
import org.joget.apps.form.model.FormRowSet;
import org.joget.apps.form.model.FormStoreBinder;
import org.joget.apps.form.service.FormService;
import org.joget.apps.form.service.FormUtil;
import org.joget.commons.util.FileManager;
import org.joget.commons.util.LogUtil;
import org.joget.commons.util.ResourceBundleUtil;
import org.joget.commons.util.SecurityUtil;
import org.joget.commons.util.StringUtil;
import org.joget.commons.util.UuidGenerator;
import org.json.JSONArray;
import org.json.JSONObject;

public class DynamicOptionsSelectbox extends SelectBox implements FormBuilderPaletteElement, FormReferenceDataRetriever, PluginWebSupport {
    public static String MESSAGE_PATH = "message/DynamicOptionsSelectbox";
    private String idField;
    
    @Override
    public String getName() {
        return AppPluginUtil.getMessage("org.joget.marketplace.dynamicoptionsselectbox.name", getClassName(), MESSAGE_PATH);

    }

    @Override
    public String getVersion() {
        return "8.0.6-Custom";
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("org.joget.marketplace.dynamicoptionsselectbox.desc", getClassName(), MESSAGE_PATH);
    }
    
    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getFormBuilderTemplate() {
        return "<label class='label'>" + getLabel() + "</label><button onclick='return false;'>" + ResourceBundleUtil.getMessage("form.dynamicoptionsselectbox.selectlabel") + "</button>";
    }

    @Override
    public String getLabel() {
        return AppPluginUtil.getMessage("org.joget.marketplace.dynamicoptionsselectbox.label", getClassName(), MESSAGE_PATH);
    }
    
    @Override
    public String getPropertyOptions() {
        String json = AppUtil.readPluginResource(getClass().getName(), "/properties/DynamicOptionsSelectbox.json", null, true, MESSAGE_PATH);
        return json;
    }
    
    @Override
    public String getFormBuilderCategory() {
        return FormBuilderPalette.CATEGORY_CUSTOM;
    }

    @Override
    public int getFormBuilderPosition() {
        return 350;
    }
    
    @Override
    public String renderTemplate(FormData formData, Map dataModel) {
        String template = "DynamicOptionsSelectbox.ftl";

        // set value
        String[] valueArray = FormUtil.getElementPropertyValues(this, formData);
        List<String> values = Arrays.asList(valueArray);
        dataModel.put("values", values);

        // set options
//        Collection<Map> optionMap = getOptionMap(valueArray, formData);
//        dataModel.put("options", optionMap);

        boolean ajaxLoading = "true".equalsIgnoreCase(getPropertyString("ajaxLoading"));

        Collection<Map> optionMap;

        if (ajaxLoading) {
            optionMap = getSelectedOptionMap(valueArray, formData);
        } else {
            optionMap = getOptionMap(valueArray, formData);
        }

        dataModel.put("options", optionMap);
        dataModel.put("ajaxLoading", ajaxLoading);

        AppDefinition appDef = AppUtil.getCurrentAppDefinition();
        dataModel.put("appId", appDef.getAppId());
        dataModel.put("appVersion", appDef.getVersion().toString());

        String paramName = FormUtil.getElementParameterName(this);
        String nonceList = SecurityUtil.generateNonce(
                new String[]{
                        "DynamicOptionsSelectboxAjax",
                        appDef.getAppId(),
                        appDef.getVersion().toString(),
                        paramName,
                        getPropertyString("listId")
                },
                1
        );

        dataModel.put("nonceList", nonceList);

        Object requestParamsProperty = getProperty("requestParams");
        if (requestParamsProperty != null && requestParamsProperty instanceof Object[]) {
            String requestJson = "[";
            for (Object param : ((Object[]) requestParamsProperty)) {
                Map paramMap = ((Map)param);

                if (requestJson.length() > 1) {
                    requestJson += ",";
                }
                requestJson += "{";
                requestJson += "param:'" + paramMap.get("param") + "',";
                requestJson += "field:'" + paramMap.get("field") + "',";
                requestJson += "defaultValue:'" + paramMap.get("defaultValue") + "'";
                requestJson += "}";
            }
            requestJson += "]";

            if (requestJson.length() > 2) {
                dataModel.put("requestParams", requestJson);
            }
        }

        List<Map<String, String>> actionList = new ArrayList<Map<String, String>>();

        Object actionsProperty = getProperty("actions");

        if (actionsProperty != null && actionsProperty instanceof Object[]) {
            for (Object actionObj : ((Object[]) actionsProperty)) {
                Map actionMap = (Map) actionObj;

                String actionLabel = actionMap.get("actionLabel") != null ? actionMap.get("actionLabel").toString() : "";
                String formDefId = actionMap.get("formDefId") != null ? actionMap.get("formDefId").toString() : "";

                if (formDefId != null && !formDefId.isEmpty()) {
                    Form actionForm = getForm(formDefId);

                    if (actionForm != null) {
                        String encryptedJson = getSelectedFormJson(actionForm);
                        String escapedJson = StringEscapeUtils.escapeHtml(encryptedJson);

                        String nonceForm = SecurityUtil.generateNonce(
                                new String[]{"EmbedForm", appDef.getAppId(), appDef.getVersion().toString(), encryptedJson},
                                1
                        );

                        Map<String, String> preparedAction = new HashMap<String, String>();
                        preparedAction.put("actionLabel", actionLabel);
                        preparedAction.put("formDefId", formDefId);
                        preparedAction.put("json", escapedJson);
                        preparedAction.put("nonce", nonceForm);

                        actionList.add(preparedAction);
                    }
                }
            }
        }

        dataModel.put("actionList", actionList);

        JSONArray additionalFieldsArray = new JSONArray();

        Object additionalFieldsProperty = getProperty("additionalFields");

        if (additionalFieldsProperty != null && additionalFieldsProperty instanceof Object[]) {
            for (Object obj : ((Object[]) additionalFieldsProperty)) {
                Map fieldMap = (Map) obj;

                String fieldId = fieldMap.get("fieldId") != null ? fieldMap.get("fieldId").toString() : "";
                String fieldValue = fieldMap.get("fieldValue") != null ? fieldMap.get("fieldValue").toString() : "";

                if (fieldId != null && !fieldId.trim().isEmpty()) {
                    JSONObject fieldObj = new JSONObject();
                    fieldObj.put("fieldId", fieldId);
                    fieldObj.put("fieldValue", fieldValue);
                    additionalFieldsArray.put(fieldObj);
                }
            }
        }

        dataModel.put("additionalFields", StringEscapeUtils.escapeHtml(additionalFieldsArray.toString()));


        String html = FormUtil.generateElementHtml(this, formData, template, dataModel);
        return html;
        
    }

    public FormRowSet loadFormRows(String[] primaryKeyValues, FormData formData) {
        FormRowSet rowSet = new FormRowSet();
        DataListCollection list = getDataListCollection(primaryKeyValues, formData);
        if (list != null && !list.isEmpty()) {
            Iterator i = list.iterator();
            while (i.hasNext()) {
                Map item = (Map) i.next();
                FormRow row = new FormRow();
                row.putAll(item);
                rowSet.add(row);
            }
        }
        return rowSet;
    }

     @Override
    public FormData formatDataForValidation(FormData formData) {
        String[] paramValues = FormUtil.getRequestParameterValues(this, formData);
        String paramName = FormUtil.getElementParameterName(this);
        
        if ((paramValues == null || paramValues.length == 0) && FormUtil.isFormSubmitted(this, formData)) {
            formData.addRequestParameterValues(paramName, new String[]{""});
        } else if (paramValues != null && FormUtil.isFormSubmitted(this, formData)) {
            //check & remove invalid data from values
            Collection<String> newValues = new ArrayList<String>();
            Set<String> allValues = new HashSet<String>();
            Collection<Map> optionMap;

            if ("true".equalsIgnoreCase(getPropertyString("ajaxLoading"))) {
                optionMap = getSelectedOptionMap(paramValues, formData);
            } else {
                optionMap = getOptionMap(paramValues, formData);
            }

            for (Map option : optionMap) {
                if (option.containsKey(FormUtil.PROPERTY_VALUE)) {
                    allValues.add(option.get(FormUtil.PROPERTY_VALUE).toString());
                }
            }
            for (String pv : paramValues) {
                if (allValues.contains(pv)) {
                    newValues.add(pv);
                }
            }
            
            if (newValues.isEmpty()) {
                newValues.add("");
            }
            
            formData.addRequestParameterValues(paramName, newValues.toArray(new String[0]));
        }
        return formData;
    }
    
  public Collection<Map> getOptionMap(String[] valueArray, FormData formData){
        Collection<Map> options = new ArrayList<Map>();
        // add empty option
      Map optionEmpty = new HashMap();
      optionEmpty.put(FormUtil.PROPERTY_VALUE, "");
      optionEmpty.put(FormUtil.PROPERTY_LABEL, "");
      options.add(optionEmpty);
        options.add(optionEmpty);
        DataListCollection rows = getDataListCollection(valueArray, formData);
        if (rows != null && !rows.isEmpty()) {
            String displayField = getPropertyString("displayField");
            if (idField != null && displayField != null) {
                Iterator i = rows.iterator();
                while (i.hasNext()) {
                    Object r = i.next();
                    Map option = new HashMap();
                    option.put(FormUtil.PROPERTY_VALUE, DataListService.evaluateColumnValueFromRow(r, idField));
                    option.put(FormUtil.PROPERTY_LABEL, DataListService.evaluateColumnValueFromRow(r, displayField));

                    options.add(option);
                }
            }
        }
        return options;
    }

    public Collection<Map> getSelectedOptionMap(String[] valueArray, FormData formData) {
        Collection<Map> options = new ArrayList<Map>();

        Map emptyOption = new HashMap();
        emptyOption.put(FormUtil.PROPERTY_VALUE, "");
        emptyOption.put(FormUtil.PROPERTY_LABEL, "");
        options.add(emptyOption);

        if (valueArray == null || valueArray.length == 0 || (valueArray.length == 1 && valueArray[0].isEmpty())) {
            return options;
        }

        DataListCollection rows = getDataListCollection(valueArray, formData, null, null);

        if (rows != null && !rows.isEmpty()) {
            String displayField = getPropertyString("displayField");

            for (Object row : rows) {
                Map option = new HashMap();
                option.put(FormUtil.PROPERTY_VALUE, DataListService.evaluateColumnValueFromRow(row, idField));
                option.put(FormUtil.PROPERTY_LABEL, DataListService.evaluateColumnValueFromRow(row, displayField));
                options.add(option);
            }
        }

        return options;
    }

    protected DataListCollection getDataListCollection(String[] valueArray, FormData formData) {
        return getDataListCollection(valueArray, formData, null, null);
    }



    protected DataListCollection getDataListCollection(String[] valueArray, FormData formData, String keyword, Integer size) {
        DataListCollection rows = null;
  
        AppDefinition appDef = AppUtil.getCurrentAppDefinition();
        DatalistDefinitionDao datalistDefinitionDao = (DatalistDefinitionDao) AppUtil.getApplicationContext().getBean("datalistDefinitionDao");
        DatalistDefinition datalistDefinition = datalistDefinitionDao.loadById(getPropertyString("listId"), appDef);
        if (datalistDefinition != null && datalistDefinition.getJson() != null) {
        String json = datalistDefinition.getJson();

            //populate request params
            Object requestParamsProperty = getProperty("requestParams");
            String[] paramName= null;
            String[] paramValues = null;
            if (requestParamsProperty != null && requestParamsProperty instanceof Object[]) {
                Form form = FormUtil.findRootForm(this);

                if (form != null){
                    for (Object param : ((Object[]) requestParamsProperty)) {
                        Map paramMap = ((Map)param);
                        String parameter = (String) paramMap.get("param");
                        String fieldId = (String) paramMap.get("field");
                        String defaultValue = (String) paramMap.get("defaultValue");
                        String strippedParam = parameter != null ? parameter.replaceAll("^d-\\d+-fn_", ""): null;
                       
                        String paramValue = "";

                        if (fieldId != null && !fieldId.isEmpty()) {
                            Element field = FormUtil.findElement(fieldId, form, formData);
                            paramValues = FormUtil.getElementPropertyValues(field, formData);
                        }

                        if (!(paramValues != null && paramValues.length > 0)) {
                            paramValues = new String[]{defaultValue};
                        }

                        if (parameter != null) {
                            paramName = new String[]{ strippedParam };
                        }

                        paramValue = FormUtil.generateElementPropertyValues(paramValues);
                        json = json.replaceAll(StringUtil.escapeRegex("#requestParam."+parameter+"#"), StringUtil.escapeRegex(paramValue));
                    }
                }
            }

            DataListService dataListService = (DataListService) AppUtil.getApplicationContext().getBean("dataListService");
            DataList dataList = dataListService.fromJson(json);

            DataListBinder binder = dataList.getBinder();
            idField = getPropertyString("idField");
            if (binder != null) {
                Collection<DataListFilterQueryObject> queries = new ArrayList<DataListFilterQueryObject>();
                DataListFilterQueryObject[] datalistFilter = dataList.getFilterQueryObjects();
                queries.addAll(Arrays.asList(datalistFilter));

                if (idField == null || idField.isEmpty()) {
                    idField = binder.getPrimaryKeyColumnName();
                }
                
                //the query should be `where filter clauses and (existing values or keyword)`
                String query = "";
                List<String> values = new ArrayList<String>();

                if (valueArray != null && valueArray.length > 0) {
                    List<String> placeholders = new ArrayList<String>();
                    for (String value : valueArray) {
                        if (value != null && !value.isEmpty()) {
                            placeholders.add("?");
                            values.add(value);
                        }
                    }
                    if (!placeholders.isEmpty()) {
                        query = binder.getColumnName(idField) + " IN (" + String.join(",", placeholders) + ")";
                    }
                }

                if (keyword != null && !keyword.trim().isEmpty()) {
                    if (!query.isEmpty()) {
                        query += " OR ";
                    }
                    query += "LOWER(" + binder.getColumnName(getPropertyString("displayField")) + ") LIKE ?";
                    values.add("%" + keyword.trim().toLowerCase(Locale.ROOT) + "%");
                }


                if (paramValues != null && paramName != null && paramName.length > 0 && paramValues.length > 0 && !(paramValues.length == 1 && paramValues[0].isEmpty())) {
                    String column = binder.getColumnName(paramName[0]);
                    List<String> conditions = new ArrayList<String>();

                    for (String v : paramValues) {
                        if (v != null && !v.isEmpty()) {
                            conditions.add("(" + column + " = ? OR " + column + " LIKE ? OR " + column + " LIKE ? OR " + column + " LIKE ?)");
                            values.add(v);
                            values.add(v + ";%");
                            values.add("%;" + v + ";%");
                            values.add("%;" + v);
                        }
                    }

                    if (!conditions.isEmpty()) {
                        String paramQuery = "(" + String.join(" OR ", conditions) + ")";

                        if (!query.isEmpty()) {
                            query = "(" + query + ") AND " + paramQuery;
                        } else {
                            query = paramQuery;
                        }
                    }
                }

                if (!query.isEmpty()) {
                    DataListFilterQueryObject queryObject = new DataListFilterQueryObject();
                    queryObject.setOperator("AND");
                    queryObject.setQuery("(" + query + ")");
                    queryObject.setValues(values.toArray(new String[0]));
                    queries.add(queryObject);
                }

                rows = binder.getData(dataList, binder.getProperties(), queries.toArray(new DataListFilterQueryObject[0]), null, null, null, size);
            }
        }
        return rows;
    }

    public Collection<Map> getAjaxOptionMap(String[] valueArray, String keyword, FormData formData) {
        Collection<Map> options = new ArrayList<Map>();

        DataListCollection rows = getDataListCollection(valueArray, formData, keyword, 500);

        if (rows != null && !rows.isEmpty()) {
            String displayField = getPropertyString("displayField");

            for (Object row : rows) {
                Map option = new HashMap();

                option.put(
                        FormUtil.PROPERTY_VALUE,
                        DataListService.evaluateColumnValueFromRow(row, idField)
                );

                option.put(
                        FormUtil.PROPERTY_LABEL,
                        DataListService.evaluateColumnValueFromRow(row, displayField)
                );

                options.add(option);
            }
        }

        return options;
    }
 
    public static Form getForm(String formDefId) {
        Form form = null;
        if (formDefId != null && !formDefId.isEmpty()) {
            AppDefinition appDef = AppUtil.getCurrentAppDefinition();
            if (appDef != null) {
                FormDefinitionDao formDefinitionDao = (FormDefinitionDao) AppUtil.getApplicationContext().getBean("formDefinitionDao");
                FormService formService = (FormService) AppUtil.getApplicationContext().getBean("formService");
                FormDefinition formDef = formDefinitionDao.loadById(formDefId, appDef);

                if (formDef != null) {
                    String json = formDef.getJson();
                    form = (Form) formService.createElementFromJson(json);
                }
            }
        }

        return form;
    }

     protected String getSelectedFormJson(Form form) {
        if (form != null) {
            FormService formService = (FormService) AppUtil.getApplicationContext().getBean("formService");
            String json = formService.generateElementJson(form);
            
            //replace the binder in json for popup form
            try {
                JSONObject temp = new JSONObject(json);
                JSONObject jsonProps = temp.getJSONObject(FormUtil.PROPERTY_PROPERTIES);
                
                JSONObject jsonLoadBinder = new JSONObject();
                jsonLoadBinder.put(FormUtil.PROPERTY_CLASS_NAME, "org.joget.plugin.enterprise.JsonFormBinder");
                jsonLoadBinder.put(FormUtil.PROPERTY_PROPERTIES, new JSONObject());
                jsonProps.put(FormBinder.FORM_LOAD_BINDER, jsonLoadBinder);
                jsonProps.put(FormBinder.FORM_STORE_BINDER, jsonLoadBinder);
                
                json = temp.toString();
            } catch (Exception e) {
                //ignore
            }
            return SecurityUtil.encrypt(json);
        }
        setProperty(FormUtil.PROPERTY_READONLY, "true");
        
        return "";
    }

    @Override
    public void webService(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
//        LogUtil.info(getClass().getName(), "webService start - Dynamic");
        String result = request.getParameter("result");
        String pluginName = request.getParameter("pluginName");
//        LogUtil.info(getClass().getName(), "webService Params - " + new JSONObject(request.getParameterMap()));


        String action = SecurityUtil.validateStringInput(request.getParameter("action"));
        if ("ajaxSearch".equals(action)) {
            handleAjaxSearch(request, response);
            return;
        }

        if (pluginName.equalsIgnoreCase(getClassName())) {
            String formDefId = "";
            JsonObject jsonObject = JsonParser.parseString(result).getAsJsonObject();
            String recordId = jsonObject.get("id").getAsString();
            if (jsonObject.has("_tempRequestParamsMap") && !jsonObject.get("_tempRequestParamsMap").isJsonNull()) {
                JsonObject tempParams = jsonObject.getAsJsonObject("_tempRequestParamsMap");
                
                if (tempParams.has("_callback") && !tempParams.get("_callback").isJsonNull()) {
                    String[] parts = tempParams.get("_callback").getAsString().split("___");
        
                    if (parts.length > 1) {
                        formDefId = parts[1];
               
                    } 
                }

            }

            Map<String, String> additionalFieldValues = getAdditionalFieldValuesFromRequest(request, result);
//            LogUtil.info(getClass().getName(), "additionalFieldValues - " + new JSONObject(additionalFieldValues).toString());

            if (formDefId != null && !formDefId.isEmpty()) {

                AppDefinition appDef = AppUtil.getCurrentAppDefinition();
                AppService appService = (AppService) FormUtil.getApplicationContext().getBean("appService");
                FormService formService = (FormService) AppUtil.getApplicationContext().getBean("formService");
                Form form = getForm(formDefId);

                // submit
                String formDataRecordId = appService.getOriginProcessId(recordId);
                FormData formData = getFormData(result, formDataRecordId, null, form);
                JSONObject jsonResult = new JSONObject();
                if (formData != null) {
                    try {
//                        LogUtil.info(getClass().getName(), new JSONObject(formData.getRequestParams()).toString());
                        // populate store binder data for grids/subforms (they have their own store binders)
                        populateChildStoreBinderData(form, form.getStoreBinder(), formData);

                        formService.recursiveExecuteFormStoreBinders(form, form, formData);

//                        FormDataDao dao =  (FormDataDao) AppUtil.getApplicationContext().getBean("formDataDao");
//                        FormRow newRow = new FormRow();
//                        newRow.setId(formData.getPrimaryKeyValue());
//                        newRow.setProperty("category","12345678");
//
//                        FormRowSet newFormRowSet = new FormRowSet();
//                        newFormRowSet.add(newRow);
//                        dao.saveOrUpdate(form,newFormRowSet);

                        if (!additionalFieldValues.isEmpty()) {
                            FormDataDao dao = (FormDataDao) AppUtil.getApplicationContext().getBean("formDataDao");
                            FormRow newRow = new FormRow();
                            newRow.setId(formData.getPrimaryKeyValue());
                            for (Map.Entry<String, String> entry : additionalFieldValues.entrySet()) {
                                newRow.setProperty(entry.getKey(), entry.getValue());
                            }
                            FormRowSet newFormRowSet = new FormRowSet();
                            newFormRowSet.add(newRow);
                            dao.saveOrUpdate(form, newFormRowSet);
                        }


                        jsonResult.put("result", "rowAdded");
                    } catch (Exception e) {
                        LogUtil.error(getClassName(), e, e.getMessage());
                        jsonResult.put("result", "failed");
                    }
                    FormUtil.executePostFormSubmissionProccessor(form, formData);
                } else {
                    jsonResult.put("result", "failed");
                }
                String jsonResults = jsonResult.toString();
                response.getWriter().write(jsonResults);
            }
        }
    }


    private void handleAjaxSearch(HttpServletRequest request, HttpServletResponse response) throws IOException {
        AppDefinition appDef = AppUtil.getCurrentAppDefinition();

        String paramName = SecurityUtil.validateStringInput(request.getParameter("_paramName"));
        String listId = SecurityUtil.validateStringInput(request.getParameter("_listId"));

        String nonce = request.getParameter("_n");

        if (!SecurityUtil.verifyNonce(
                nonce,
                new String[]{
                        "DynamicOptionsSelectboxAjax",
                        appDef.getAppId(),
                        appDef.getVersion().toString(),
                        paramName,
                        listId
                })) {

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        setProperty("listId", listId);
        setProperty("idField", SecurityUtil.validateStringInput(request.getParameter("_idField")));
        setProperty("displayField", SecurityUtil.validateStringInput(request.getParameter("_displayField")));

        String keyword = StringUtil.stripAllHtmlTag(request.getParameter("_keyword"));

        Collection<Map> optionMap = getAjaxOptionMap(null, keyword, null);

        JSONArray jsonArray = new JSONArray();

        if (optionMap != null) {
            for (Map option : optionMap) {
                jsonArray.put(option);
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(jsonArray.toString());
    }

    protected FormData getFormData(String json, String recordId, String processId, Form form) {
        try {
            FormData formData = new FormData();
            formData.setPrimaryKeyValue(recordId);
            formData.setProcessId(processId);

            FormRowSet rows = new FormRowSet();
            FormRow row = new FormRow();
            rows.add(row);

            JSONObject jsonObject = new JSONObject(json);
            for(Iterator iterator = jsonObject.keys(); iterator.hasNext();) {
                String key = (String) iterator.next();
                if (FormUtil.PROPERTY_TEMP_REQUEST_PARAMS.equals(key)) {
                    JSONObject tempRequestParamMap = jsonObject.getJSONObject(FormUtil.PROPERTY_TEMP_REQUEST_PARAMS);
                    JSONArray tempRequestParams = tempRequestParamMap.names();
                    if (tempRequestParams != null && tempRequestParams.length() > 0) {
                        for (int l = 0; l < tempRequestParams.length(); l++) {                        
                            List<String> rpValues = new ArrayList<String>();
                            String rpKey = tempRequestParams.getString(l);
                            JSONArray tempValues = tempRequestParamMap.getJSONArray(rpKey);
                            if (tempValues != null && tempValues.length() > 0) {
                                for (int m = 0; m < tempValues.length(); m++) {
                                    rpValues.add(tempValues.getString(m));
                                }
                            }
                            formData.addRequestParameterValues(rpKey, rpValues.toArray(new String[]{}));
                        }
                    }
                } else if (FormUtil.PROPERTY_TEMP_FILE_PATH.equals(key)) {
                    JSONObject tempFileMap = jsonObject.getJSONObject(FormUtil.PROPERTY_TEMP_FILE_PATH);
                    JSONArray tempFiles = tempFileMap.names();
                    if (tempFiles != null && tempFiles.length() > 0) {
                        for (int l = 0; l < tempFiles.length(); l++) {                        
                            List<String> rpValues = new ArrayList<String>();
                            String rpKey = tempFiles.getString(l);
                            JSONArray tempValues = tempFileMap.getJSONArray(rpKey);
                            if (tempValues != null && tempValues.length() > 0) {
                                for (int m = 0; m < tempValues.length(); m++) {
                                    String path = tempValues.getString(m);
                                    File file = FileManager.getFileByPath(path);
                                    if (file != null & file.exists()) {
                                        String newPath = UuidGenerator.getInstance().getUuid() + File.separator + file.getName();
                                        FileUtils.copyFile(file, new File(FileManager.getBaseDirectory(), newPath));
                                        rpValues.add(newPath);
                                    }
                                }
                            }
                            row.putTempFilePath(rpKey, rpValues.toArray(new String[]{}));
                        }
                    }
                } else {
                    String value = jsonObject.getString(key);
                    row.setProperty(key, value);
                }
            }
            row.setId(recordId);
            formData.setStoreBinderData(form.getStoreBinder(), rows);
            
            return formData;
        } catch (Exception e) {
            LogUtil.error(getClassName(), e, recordId);
            return null;
        }


    }

    /**
     * The root row is built manually in getFormData, so the format data step that normally fills
     * the store binder data of child elements with their own store binder (form grids, subforms)
     * never runs. Run it for those elements so their rows are read from the request params
     * (e.g. phone_grid_jsonrow_0) and saved by recursiveExecuteFormStoreBinders.
     */
    protected void populateChildStoreBinderData(Element parent, FormStoreBinder rootBinder, FormData formData) {
        Collection<Element> children = parent.getChildren();
        if (children == null) {
            return;
        }
        for (Element child : children) {
            FormStoreBinder childBinder = child.getStoreBinder();
            if (childBinder != null && childBinder != rootBinder) {
                try {
                    // executeElementFormatData recurses into the child's own children
                    FormUtil.executeElementFormatData(child, formData);
                } catch (Exception e) {
                    LogUtil.error(getClassName(), e, "Failed to format data for element " + child.getPropertyString("id"));
                }
            } else {
                populateChildStoreBinderData(child, rootBinder, formData);
            }
        }
    }

    protected Map<String, String> getAdditionalFieldValuesFromRequest(HttpServletRequest request, String result) {
        Map<String, String> fieldValues = new LinkedHashMap<String, String>();

        try {
            String additionalFields = request.getParameter("additionalFields");

            if ((additionalFields == null || additionalFields.isEmpty()) && result != null && !result.isEmpty()) {
                JSONObject resultObj = new JSONObject(result);

                if (resultObj.has("additionalFields") && !resultObj.isNull("additionalFields")) {
                    additionalFields = resultObj.getString("additionalFields");
                }
            }

            if (additionalFields != null && !additionalFields.isEmpty()) {

                // IMPORTANT: FTL is sending HTML escaped JSON like &quot;
                additionalFields = StringEscapeUtils.unescapeHtml(additionalFields);

//                LogUtil.info(getClassName(), "additionalFields after unescape - " + additionalFields);

                JSONArray array = new JSONArray(additionalFields);

                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);

                    String fieldId = obj.has("fieldId") && !obj.isNull("fieldId")
                            ? obj.getString("fieldId").trim()
                            : "";

                    String fieldValue = obj.has("fieldValue") && !obj.isNull("fieldValue")
                            ? obj.getString("fieldValue")
                            : "";

                    if (fieldId != null && !fieldId.isEmpty()) {
                        fieldValues.put(fieldId, fieldValue);
                    }
                }
            }
        } catch (Exception e) {
            LogUtil.error(getClassName(), e, "Error reading additionalFields");
        }

        return fieldValues;
    }

}
