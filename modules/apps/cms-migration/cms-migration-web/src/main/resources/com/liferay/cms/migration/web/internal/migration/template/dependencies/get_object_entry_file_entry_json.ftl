<#function getObjectEntryFileEntryJSON objectEntryValues objectFieldName>
	<#local fileEntryId = (objectEntryValues[objectFieldName])!0 />

	<#if !fileEntryId?is_number || (fileEntryId == 0)>
		<#return "" />
	</#if>

	<#return "{\"classPK\": \"" + fileEntryId?c + "\", \"fileEntryId\": \"" + fileEntryId?c + "\", \"groupId\": \"0\", \"uuid\": \"" + fileEntryId?c + "\"}" />
</#function>