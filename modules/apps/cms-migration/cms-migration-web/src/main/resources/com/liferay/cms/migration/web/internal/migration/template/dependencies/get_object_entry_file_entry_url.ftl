<#function getObjectEntryFileEntryURL objectEntryValues objectFieldName>
	<#local fileEntryId = (objectEntryValues[objectFieldName])!0 />

	<#if !fileEntryId?is_number || (fileEntryId == 0)>
		<#return "" />
	</#if>

	<#return (restClient.get("/headless-delivery/v1.0/documents/" + fileEntryId?c).contentUrl)!"" />
</#function>