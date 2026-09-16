(function($) {
    var dialogbox;
    var contextPath;

    var methods = {

        init: function(options) {

            var ajaxTimer = null;
            var ajaxRequest = null;
            var latestKeyword = "";

            var bindAjaxSearch = function(element) {
                var chosenContainer = element.next(".chosen-container");
                var searchInput = chosenContainer.find(".chosen-search input, .search-field input");

                searchInput
                    .off("input.dynamicAjaxSearch")
                    .on("input.dynamicAjaxSearch", function() {

                        // Exact value typed by user.
                        // Do NOT trim or modify it here.
                        var keyword = $(this).val();

                        latestKeyword = keyword;

                        if (ajaxTimer) {
                            clearTimeout(ajaxTimer);
                        }

                        // Trim only for minimum character validation.
                        if ($.trim(keyword).length < options.minTermLength) {
                            if (ajaxRequest) {
                                ajaxRequest.abort();
                                ajaxRequest = null;
                            }
                            return;
                        }

                        ajaxTimer = setTimeout(function() {

                            if (ajaxRequest) {
                                ajaxRequest.abort();
                            }

                            // Send exact typed value.
                            loadAjaxOptions(element, keyword);

                        }, options.ajaxDelay);
                    });
            };

            var initAjaxSearch = function(element) {
                bindAjaxSearch(element);
            };

            var loadAjaxOptions = function(element, keyword) {
                var params = "";

                if (options.requestParams !== undefined) {
                    params = FormUtil.getFieldsAsUrlQueryString(
                        options.requestParams,
                        element.closest("div.subform-container")
                    );

                    if (params !== "") {
                        params = "?" + params;
                    }
                }

                ajaxRequest = $.ajax({
                    url: options.contextPath
                        + "/web/json/app/"
                        + options.appId
                        + "/"
                        + options.appVersion
                        + "/plugin/org.joget.marketplace.DynamicOptionsSelectbox/service"
                        + params,

                    method: "POST",
                    dataType: "json",

                    data: {
                        action: "ajaxSearch",
                        _paramName: options.fieldName,
                        _n: options.nonce,
                        _listId: options.listId,
                        _idField: options.idField,
                        _displayField: options.displayField,
                        _keyword: keyword
                    },

                    success: function(data) {

                        /*
                         * Ignore old AJAX responses.
                         *
                         * Example:
                         * Request was sent for "man"
                         * but user has already typed "manjinder ".
                         */
                        if (keyword !== latestKeyword) {
                            return;
                        }

                        renderAjaxOptions(element, data);

                        ajaxRequest = null;
                    },

                    error: function(xhr, status, error) {
                        if (status !== "abort") {
                            console.error("DynamicSelect AJAX Search Error:", error);
                            console.error("Response:", xhr.responseText);
                        }

                        ajaxRequest = null;
                    }
                });
            };

            var renderAjaxOptions = function(element, data) {
                var selectedValues = element.val();

                if (!Array.isArray(selectedValues)) {
                    selectedValues = selectedValues ? [selectedValues] : [];
                }

                /*
                 * IMPORTANT:
                 *
                 * Do NOT read the Chosen input here.
                 * Do NOT modify latestKeyword here.
                 *
                 * latestKeyword must always represent
                 * exactly what the user typed.
                 */

                // Remove old AJAX options.
                // Preserve placeholder and selected options.
                element.find("option").each(function() {
                    var option = $(this);
                    var value = option.val();

                    if (value !== "" && $.inArray(value, selectedValues) === -1) {
                        option.remove();
                    }
                });

                // Add new AJAX options.
                if ($.isArray(data)) {

                    $.each(data, function(index, item) {

                        if (!item) {
                            return;
                        }

                        var value = item.value;
                        var label = item.label;

                        if (value === undefined || value === null || value === "") {
                            return;
                        }

                        if (label === undefined || label === null) {
                            label = value;
                        }

                        var exists = element.find("option").filter(function() {
                            return $(this).val() == value;
                        }).length > 0;

                        if (!exists) {
                            var option = $("<option></option>");

                            option.attr("value", value);
                            option.attr("html", label);
                            option.text(label);

                            element.append(option);
                        }
                    });
                }

                /*
                 * Save exact text before Chosen refreshes.
                 */
                var typedValue = latestKeyword;

                /*
                 * Chosen rebuilds its internal UI.
                 */
                element.trigger("chosen:updated");

                /*
                 * Wait until Chosen has finished rebuilding.
                 */
                setTimeout(function() {

                    var chosenContainer = element.next(".chosen-container");
                    var input = chosenContainer.find(".chosen-search input, .search-field input");
                    var chosen = element.data("chosen");

                    /*
                     * Restore exact user text.
                     * Includes spaces and exact casing.
                     */
                    input.val(typedValue);

                    if (chosen && chosen.search_field) {
                        chosen.search_field.val(typedValue);
                    }

                    /*
                     * Do not allow placeholder to replace typed text.
                     */
                    if (typedValue.length > 0) {
                        input.attr("placeholder", "");

                        if (chosen && chosen.search_field) {
                            chosen.search_field.attr("placeholder", "");
                        }
                    }

                    /*
                     * chosen:updated can recreate the input,
                     * therefore bind AJAX again.
                     */
                    bindAjaxSearch(element);

                    /*
                     * Focus input again.
                     */
                    input.focus();

                    /*
                     * Keep cursor at the end.
                     */
                    if (
                        input.length
                        && input[0]
                        && typeof input[0].setSelectionRange === "function"
                    ) {
                        var length = typedValue.length;

                        input[0].setSelectionRange(length, length);
                    }

                }, 0);
            };

            return this.each(function() {

                var element = $(this);

                contextPath = options.contextPath;

                $(this).data('fieldName', options.fieldName);
                $(this).data('appId', options.appId);
                $(this).data('appVersion', options.appVersion);
                $(this).data('formDefId', options.formDefId);
                $(this).data('label', options.buttonLabel);
                $(this).data('title', options.title);
                $(this).data('primaryKey', options.primaryKey);
                $(this).data('idField', options.idField);
                $(this).data('displayField', options.displayField);
                $(this).data('type', (options.multiple == "true") ? "" : "single");
                $(this).data('requestParams', options.requestParams);
                $(this).data('width', options.width);
                $(this).data('height', options.height);
                $(this).data('nonce', options.nonce);
                $(this).data('json', options.json);
                $(this).data('buttonPrimary', options.buttonPrimary);
                $(this).data('buttonInlineStyle', options.buttonInlineStyle);

                // Check for read-only setting.
                var readOnly = false;

                if (options && options.readOnly) {
                    element.attr("readonly", "true");
                    readOnly = true;
                }

                // Chosen width.
                var width = "40%";

                if (
                    options
                    && options.width !== undefined
                    && options.width !== ""
                ) {
                    width = options.width;
                }

                if ($(window).width() <= 767) {
                    width = "100%";
                }

                if ($("body").hasClass("rtl")) {
                    $(element).addClass("chosen-rtl");
                }

                var getPlaceholder = function() {
                    var placeholder = "";

                    if ($(element).find("option[value=\"\"]").length > 0) {

                        placeholder = $(element)
                            .find("option[value=\"\"]")
                            .text();

                        $(element)
                            .find("option[value=\"\"]")
                            .text("");
                    }

                    if (placeholder === "") {
                        placeholder = " ";
                    }

                    return placeholder;
                };

                // Initialize Chosen.
                $(element).chosen({
                    width: "100%",
                    placeholder_text: getPlaceholder()
                });

                /*
                 * AJAX search only when enabled.
                 */
                if (options.ajaxLoading === "true") {
                    initAjaxSearch(element);
                }

                if (readOnly) {
                    $(element)
                        .prop("disabled", true)
                        .trigger("chosen:updated")
                        .prop("disabled", false);
                }

                var wrapper = element.closest(".dynamicselect_addbutton");

                wrapper
                    .off("click.dynamicselectActionMain")
                    .on(
                        "click.dynamicselectActionMain",
                        ".dynamic-action-main",
                        function(e) {

                            e.preventDefault();
                            e.stopPropagation();

                            var menu = $(this)
                                .closest(".dynamic-action-wrapper")
                                .find(".dynamic-action-menu");

                            $(".dynamic-action-menu")
                                .not(menu)
                                .hide();

                            menu.toggle();

                            return false;
                        }
                    );

                wrapper
                    .off("click.dynamicselectActionItem")
                    .on(
                        "click.dynamicselectActionItem",
                        ".dynamic-action-item",
                        function(e) {

                            e.preventDefault();
                            e.stopPropagation();

                            var action = {
                                formDefId: $(this).attr("data-formdefid"),
                                nonce: $(this).attr("data-nonce"),
                                json: $(this).attr("data-json")
                            };

                            $(this)
                                .closest(".dynamic-action-menu")
                                .hide();

                            methods.popupForm.call(element, action);

                            $(".boxy-wrapper .close").focus();

                            return false;
                        }
                    );

                $(document)
                    .off("click.dynamicselectActionClose")
                    .on("click.dynamicselectActionClose", function() {
                        $(".dynamic-action-menu").hide();
                    });

                // Refresh selected values display.
                methods.refresh.apply(element);
            });
        },

        getFrameId: function(id) {
            return "popupSelectFrame_" + id;
        },

        initPopupDialog: function(args) {

            var frameId = methods.getFrameId(
                $(this).attr("id")
            );

            var width = $(this).data('width');
            var height = $(this).data('height');

            JPopup.create(
                frameId,
                args.title,
                width,
                height
            );
        },

        popupForm: function(action) {

            var element = $(this);

            var frameId = methods.getFrameId(
                element.attr("id")
            );

            var width = element.data('width');
            var height = element.data('height');

            var formDefId = action.formDefId;
            var nonce = action.nonce;
            var json = action.json;

            var url = contextPath
                + '/web/app/'
                + element.data('appId')
                + '/'
                + element.data('appVersion')
                + '/form/embed?_submitButtonLabel=Submit'
                + UI.userviewThemeParams();

            var vars = {
                _callback: element.attr("id") + "___" + formDefId,
                _setting: "{}",
                _nonce: nonce,
                _json: json
            };

            if (element.data('additionalFields')) {
                vars._additionalFields = JSON.stringify(
                    element.data('additionalFields')
                );
            }

            JPopup.show(
                frameId,
                url,
                vars,
                "",
                width,
                height
            );
        },

        add: function() {

            return this.each(function() {

                var methodName = $(this).attr('id');

                methods.popupForm.call(
                    this,
                    methodName
                );
            });
        },

        submitForm: function(args) {

            var element = $(this);

            var frameId = methods.getFrameId(
                element.attr("id")
            );

            $.ajax({
                type: "POST",
                data: args,
                dataType: "json",

                url: contextPath
                    + '/web/json/app/'
                    + element.data('appId')
                    + '/'
                    + element.data('appVersion')
                    + '/plugin/org.joget.marketplace.DynamicOptionsSelectbox/service',

                success: function(response) {

                    if (response.result === "rowAdded") {

                        JPopup.hide(frameId);

                    } else if (response.result === "failed") {

                        JPopup.hide(frameId);

                        var button = element
                            .closest(".dynamicselect_addbutton")
                            .find(".dynamic-action-main");

                        button.after(
                            "<div style='color: red;' class='col-sm-auto error-message'>"
                            + "Error adding record."
                            + "</div>"
                        );
                    }
                },

                error: function(xhr, status, error) {

                    console.error(
                        "DynamicSelect submitForm AJAX Error:",
                        error
                    );

                    console.error(
                        "Response:",
                        xhr.responseText
                    );

                    JPopup.hide(frameId);

                    var button = element
                        .closest(".dynamicselect_addbutton")
                        .find(".dynamic-action-main");

                    button.after(
                        "<div style='color: red;' class='col-sm-auto error-message'>"
                        + "Error adding record."
                        + "</div>"
                    );
                }
            });
        },

        addOption: function(args) {

            return this.each(function() {

                var element = $(this);

                if (!args || !args.result) {
                    console.error(
                        "No callback result found."
                    );
                    return;
                }

                var obj = [];

                try {

                    obj = [
                        JSON.parse(args.result)
                    ];

                } catch (e) {

                    console.error(
                        "Unable to parse callback result:",
                        e
                    );

                    console.error(
                        "Raw result:",
                        args.result
                    );

                    return;
                }

                var row = obj[0];

                var idField = element.data("idField");
                var displayField = element.data("displayField");

                var value = args.id;

                if (idField && idField !== "") {
                    value = row[idField];
                }

                if (
                    !value
                    || $.trim(value) === ""
                ) {
                    value = row.id;
                }

                if (
                    !value
                    || $.trim(value) === ""
                ) {
                    console.error(
                        "Unable to resolve option value."
                    );
                    return;
                }

                var label = "";

                if (
                    displayField
                    && displayField !== ""
                ) {
                    label = row[displayField];
                }

                if (
                    !label
                    || $.trim(label) === ""
                ) {

                    if (row.client_type === "I") {

                        label = $.trim(
                            (row.first_name || "")
                            + " "
                            + (row.middle_name || "")
                            + " "
                            + (row.last_name || "")
                        );
                    }
                }

                if (
                    !label
                    || $.trim(label) === ""
                ) {

                    label =
                        row.client_name
                        || row.organization_name
                        || row.company_name
                        || row.name
                        || value;
                }

                var existingOption = element
                    .find("option")
                    .filter(function() {
                        return $(this).val() == value;
                    });

                if (existingOption.length === 0) {

                    var option = $("<option></option>");

                    option.attr(
                        "value",
                        value
                    );

                    option.attr(
                        "html",
                        label
                    );

                    option.text(label);

                    element.append(option);
                }

                var val = element.val();

                if (
                    typeof val === "string"
                    && val !== ""
                ) {

                    val = element.attr("multiple")
                        ? [val]
                        : [];

                } else if (!val) {

                    val = [];
                }

                if (
                    $.inArray(value, val) === -1
                ) {
                    val.push(value);
                }

                element.val(val);

                element.trigger(
                    "chosen:updated"
                );

                element.trigger(
                    "change"
                );

                methods.refresh.apply(
                    element
                );

                $(
                    "[name='"
                    + element.data("fieldName")
                    + "']"
                ).trigger("change");
            });
        },

        refresh: function() {

            return this.each(function() {

                var element = $(this);

                var elementId = element.attr("id");

                var readOnly = element.attr("readonly");

                var selectorItems = element
                    .closest(".dynamicselect_addbutton")
                    .next(".selector_element")
                    .find(".selector_items");

                selectorItems.empty();

                element
                    .children("option:selected")
                    .each(function(index, el) {

                        var value = $(el).val();

                        var label = $(el).attr("html");

                        if (
                            !label
                            || label === ''
                        ) {
                            label = $(el).text();
                        }

                        var span =
                            '<span class="selector_item">';

                        if (!readOnly) {

                            span +=
                                '<a class="selector_remove" href="#">x</a>';
                        }

                        if (readOnly) {

                            span +=
                                '<input type="hidden" class="selector_id" id="'
                                + elementId
                                + '" name="'
                                + element.data("fieldName")
                                + '" />';
                        }

                        span +=
                            '<span class="selector_label">'
                            + label
                            + '</span></span>';

                        var s = $(span);

                        if (readOnly) {

                            s.find("input")
                                .attr(
                                    "value",
                                    value
                                );

                        } else {

                            s.find(".selector_label")
                                .attr(
                                    "option-value",
                                    value
                                );
                        }

                        selectorItems.append(s);
                    });
            });
        }

    };

    $.fn.dynamicselect = function(method) {

        if (methods[method]) {

            return methods[method].apply(
                this,
                Array.prototype.slice.call(
                    arguments,
                    1
                )
            );

        } else if (
            typeof method === 'object'
            || !method
        ) {

            return methods.init.apply(
                this,
                arguments
            );

        } else {

            $.error(
                'Method '
                + method
                + ' does not exist on jQuery.dynamicselect'
            );
        }
    };

})(jQuery);