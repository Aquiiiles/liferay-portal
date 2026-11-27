/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Option, Picker} from '@clayui/core';
import React from 'react';

import {IOption} from '../../types/Form';

import '../../../css/components/FormPicker.scss';

interface IProps {
	id: string;
	items: IOption[];
	labelId: string;
	name: string;
	onChange: (value: string) => void;
	required?: boolean;
	value: string;
}

export default function FormPicker({
	id,
	items,
	labelId,
	name,
	onChange,
	required,
	value,
}: IProps) {
	const label = items.find((item) => item.value === value)?.label;

	return (
		<>
			<Picker
				aria-labelledby={labelId}
				aria-required={required}
				className="cms-migration-form-picker lfr-portal-tooltip text-truncate"
				data-title={label}
				data-tooltip-align="top"
				id={id}
				items={items}
				messages={{
					itemDescribedby: Liferay.Language.get(
						'you-are-currently-on-a-text-element,-inside-of-a-list-box'
					),
					itemSelected: Liferay.Language.get('x-selected'),
					scrollToBottomAriaLabel:
						Liferay.Language.get('scroll-to-bottom'),
					scrollToTopAriaLabel: Liferay.Language.get('scroll-to-top'),
				}}
				onSelectionChange={(key: React.Key) => onChange(String(key))}
				placeholder={Liferay.Language.get('select-an-option')}
				selectedKey={value}

				// The menu takes the larger of this width and the button width, so
				// zero keeps it as wide as the field

				width={0}
			>
				{(item: IOption) => (
					<Option key={item.value} textValue={item.label}>
						<span className="d-block text-break text-wrap">
							{item.label}
						</span>
					</Option>
				)}
			</Picker>

			<input name={name} type="hidden" value={value} />
		</>
	);
}
