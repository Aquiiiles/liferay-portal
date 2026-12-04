<#function getObjectEntryFieldValue objectEntryValues objectFieldName>
	<#local value = (objectEntryValues[objectFieldName + "_i18n"][locale.toString()])!(objectEntryValues[objectFieldName])!"" />

	<#if value?is_boolean>
		<#return value?c />
	</#if>

	<#if value?is_date_like>
		<#return value?string("yyyy-MM-dd") />
	</#if>

	<#if value?is_number>
		<#return value?c />
	</#if>

	<#return value />
</#function>