/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

/**
 * @author Albert Gomes Cabral
 */
public class RepeatableGroup {

	/**
	 * @param objectDefinitionId the ID of the object definition of the items
	 * @param objectRelationshipName the name of the relationship from the
	 *        parent object definition to the items
	 * @param restContextPath the REST context path of the parent object
	 *        definition
	 */
	public RepeatableGroup(
		long objectDefinitionId, String objectRelationshipName,
		String restContextPath) {

		_objectDefinitionId = objectDefinitionId;
		_objectRelationshipName = objectRelationshipName;
		_restContextPath = restContextPath;
	}

	public long getObjectDefinitionId() {
		return _objectDefinitionId;
	}

	public String getObjectRelationshipName() {
		return _objectRelationshipName;
	}

	public String getRESTContextPath() {
		return _restContextPath;
	}

	private final long _objectDefinitionId;
	private final String _objectRelationshipName;
	private final String _restContextPath;

}