<#function getLayoutFriendlyURL data>
	<#if !data?has_content || !data?trim?starts_with("{")>
		<#return "" />
	</#if>

	<#local jsonObject = jsonFactoryUtil.createJSONObject(data) />

	<#local friendlyURL = jsonObject.getString("value") />

	<#if !friendlyURL?has_content>
		<#return "" />
	</#if>

	<#local pathFriendlyURL = themeDisplay.getPathFriendlyURLPublic() />

	<#if jsonObject.getBoolean("privateLayout")>
		<#local pathFriendlyURL = themeDisplay.getPathFriendlyURLPrivateGroup() />
	</#if>

	<#return pathFriendlyURL + ((restClient.get("/headless-admin-user/v1.0/sites/" + jsonObject.getString("groupId")).friendlyUrlPath)!"") + friendlyURL />
</#function>