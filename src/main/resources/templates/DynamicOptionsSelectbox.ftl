<div class="form-cell" ${elementMetaData!}>

    <#if (element.properties.readonly! == 'true' && element.properties.readonlyLabel! == 'true') >
        <label field-tooltip="${elementParamName!}" class="label">${element.properties.label} <span class="form-cell-validator">${decoration}</span><#if error??> <span class="form-error-message">${error}</span></#if></label>
        <div class="form-cell-value">
            <#list options as option>
                <#if values?? && values?seq_contains(option.value!)>
                    <label class="readonly_label">
                        <span>${option.label!?html}</span>
                        <input id="${elementParamName!}" name="${elementParamName!}" type="hidden" value="${option.value!?html}" />
                    </label>
                </#if>
            </#list>
        </div>
        <div style="clear:both;"></div>
    <#else>
        <#if !(request.getAttribute("org.joget.marketplace.DynamicOptionsSelectbox_EDITABLE")??) >
            <script type="text/javascript" src="${request.contextPath}/plugin/org.joget.marketplace.DynamicOptionsSelectbox/js/jquery.dynamicselect.js"></script>
            <script type="text/javascript" src="${request.contextPath}/js/chosen/chosen.jquery.js"></script>
            <link rel="stylesheet" type="text/css" href="${request.contextPath}/js/chosen/chosen.css" />
        </#if>
        <label class="label">
            ${element.properties.label!}
            <span class="form-cell-validator">${decoration}</span>
            <#if error??> <span class="form-error-message">${error}</span></#if>
        </label>

        <div class="container-fluid dynamicselect_addbutton">
            <div class="row">
                <select id="dynamicselect_${element.properties.elementUniqueKey!}"
                        name="${elementParamName!}"
                        <#if element.properties.multiple! == 'true'>multiple="multiple" data-role="none" data-native-menu="true"</#if>
                        class="col ${elementParamName!} <#if error??>form-error-cell</#if>"
                        <#if element.properties.readonly! == 'true'> disabled </#if>>
                    <#list options as option>
                        <option value="${option.value!?html}"
                                html="${option.label!?html}"
                                grouping="${option.grouping!?html}"
                                <#if values?? && values?seq_contains(option.value!)>selected</#if>>
                            ${option.label!?html}
                        </option>
                    </#list>
                </select>

                <#if actionList?? && actionList?size gt 0 && element.properties.readonly! != 'true'>
                    <div class="dynamic-action-wrapper col-sm-auto">

                        <#if actionList?size == 1>
                            <#list actionList as action>
                                <button type="button"
                                        class="btn btn-sm btn-primary dynamic-action-item dynamic-action-single"
                                        data-formdefid="${action.formDefId!?html}"
                                        data-nonce="${action.nonce!?html}"
                                        data-json="${action.json!?html}">
                                    ${action.actionLabel!?html}
                                </button>
                            </#list>
                        <#else>
                            <button type="button" class="btn btn-sm btn-primary dynamic-action-main">
                                ${element.properties.buttonLabel!?html}
                            </button>

                            <div class="dynamic-action-menu" style="display:none;">
                                <#list actionList as action>
                                    <button type="button"
                                            class="dynamic-action-item"
                                            data-formdefid="${action.formDefId!?html}"
                                            data-nonce="${action.nonce!?html}"
                                            data-json="${action.json!?html}">
                                        ${action.actionLabel!?html}
                                    </button>
                                </#list>
                            </div>
                        </#if>

                    </div>
                </#if>
            </div>
        </div>
        <script type="text/javascript">
            $(document).ready(function() {
                var element = $("#dynamicselect_${element.properties.elementUniqueKey!}[name='${elementParamName!}']");

                element.dynamicselect({
                    contextPath: "${request.contextPath}",
                    title: "${elementParamName!}",
                    fieldName: "${elementParamName!}",
                    readOnly: "${element.properties.readonly!}",
                    primaryKey: "${element.properties.primaryKey!}",
                    idField: "${element.properties.idField!?html}",
                    displayField: "${element.properties.displayField!?html}",
                    buttonLabel: "${element.properties.buttonLabel!?html}",
                    appId : "${appId!}",
                    appVersion : "${appVersion!}",
                    height: "${element.properties.height!}",
                    width: "${element.properties.width!}",
                    multiple: "${element.properties.multiple!}",
                    buttonPrimary: "${element.properties.buttonPrimary!}",
                    buttonInlineStyle: "${element.properties.buttonInlineStyle!}",
                    ajaxLoading: "${element.properties.ajaxLoading!'false'}",
                    minTermLength: parseInt("${element.properties.minTermLength!'3'}", 10),
                    ajaxDelay: 300,
                    nonce: "${nonceList!}",
                    listId: "${element.properties.listId!}",
                    <#if requestParams??>requestParams:${requestParams},</#if>
                    <#if additionalFields??>additionalFields: "${additionalFields}"</#if>
                });

                element.dynamicselect("initPopupDialog", {
                    contextPath: "${request.contextPath}"
                });
            });

            <#if actionList?? && actionList?size gt 0>
            <#list actionList as action>
            function dynamicselect_${element.properties.elementUniqueKey!}___${action.formDefId!}(args) {
                <#--console.log("========== DynamicSelect Popup Callback Called ==========");-->
                <#--console.log("Callback form:", "${action.formDefId!}");-->
                <#--console.log("Callback args:", args);-->

                var element = $("#dynamicselect_${element.properties.elementUniqueKey!}[name='${elementParamName!}']");

                args.additionalFields = '${additionalFields!}';

                element.dynamicselect("submitForm", args);
                element.dynamicselect("addOption", args);
            }
            </#list>
            <#else>
            function dynamicselect_${element.properties.elementUniqueKey!}___${element.properties.formDefId!}(args) {
                // console.log("========== DynamicSelect Popup Callback Called ==========");
                // console.log("Callback args:", args);

                var element = $("#dynamicselect_${element.properties.elementUniqueKey!}[name='${elementParamName!}']");

                args.additionalFields = '${additionalFields!}';

                element.dynamicselect("submitForm", args);
                element.dynamicselect("addOption", args);
            }
            </#if>
        </script>
    </#if>
</div>


<style>
    .dynamicselect_addbutton {
        width: 80%;
        max-width: 80%;
        padding-left: 0 !important;
        padding-right: 0 !important;
        margin-left: 0 !important;
        margin-right: 0 !important;
        box-sizing: border-box;
    }

    .dynamicselect_addbutton .row {
        display: flex;
        align-items: flex-start;
        flex-wrap: nowrap;
        gap: 8px;
        width: 100%;
        max-width: 100%;
        padding-left: 0 !important;
        padding-right: 0 !important;
        margin-left: 0 !important;
        margin-right: 0 !important;
        box-sizing: border-box;
    }

    .dynamicselect_addbutton .chosen-container {
        flex: 1 1 auto;
        width: 100% !important;
        min-width: 0;
        padding-left: 0 !important;
        padding-right: 0 !important;
        margin-left: 0 !important;
        margin-right: 0 !important;
        box-sizing: border-box;
    }

    .dynamicselect_addbutton .chosen-container-multi,
    .dynamicselect_addbutton .chosen-container-single {
        width: 100% !important;
    }

    .dynamicselect_addbutton .chosen-container .chosen-choices,
    .dynamicselect_addbutton .chosen-container .chosen-single {
        width: 100% !important;
        box-sizing: border-box;
    }

    .dynamicselect_addbutton .dynamic-action-wrapper {
        position: relative;
        flex: 0 0 auto;
        width: auto;
        padding-left: 0 !important;
        padding-right: 0 !important;
        margin-left: 0 !important;
        margin-right: 0 !important;
        box-sizing: border-box;
    }

    .dynamicselect_addbutton .dynamic-action-main,
    .dynamicselect_addbutton .dynamic-action-single {
        height: 34px;
        white-space: nowrap;
        margin: 0 !important;
        box-sizing: border-box;
    }

    .dynamic-action-menu {
        position: absolute;
        top: 100%;
        right: 0;
        background: #fff;
        border: 1px solid #ddd;
        min-width: 180px;
        z-index: 99999;
        box-shadow: 0 4px 12px rgba(0,0,0,0.12);
        box-sizing: border-box;
    }

    .dynamic-action-item {
        display: block;
        width: 100%;
        padding: 8px 12px;
        border: 0;
        background: #fff;
        text-align: left;
        cursor: pointer;
        box-sizing: border-box;
    }

    .dynamic-action-item:hover {
        background: #f5f5f5;
    }

    .dynamic-action-single {
        display: inline-block;
        width: auto;
        background: #0d6efd;
        color: #fff;
        border: 1px solid #0d6efd;
        text-align: center;
        padding: 4px 10px;
    }

    .dynamic-action-single:hover {
        background: #0b5ed7;
        color: #fff;
    }

    @media (max-width: 767px) {
        .dynamicselect_addbutton {
            width: 100%;
            max-width: 100%;
        }

        .dynamicselect_addbutton .row {
            flex-wrap: wrap;
        }

        .dynamicselect_addbutton .chosen-container {
            flex: 0 0 100%;
            width: 100% !important;
            max-width: 100% !important;
        }

        .dynamicselect_addbutton .dynamic-action-wrapper {
            flex: 0 0 100%;
            width: 100%;
            max-width: 100%;
        }

        .dynamicselect_addbutton .dynamic-action-main,
        .dynamicselect_addbutton .dynamic-action-single {
            width: 100%;
        }

        .dynamic-action-menu {
            left: 0;
            right: auto;
            width: 100%;
        }
    }


    .dynamicselect_addbutton .chosen-container-multi .chosen-choices .search-field {
        width: 100% !important;
        float: none !important;
    }

    .dynamicselect_addbutton .chosen-container-multi .chosen-choices .search-field input {
        width: 100% !important;
        min-width: 150px !important;
        box-sizing: border-box !important;
    }
</style>
