/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import FormPicker from '../../../src/main/resources/META-INF/resources/js/components/configuration/FormPicker';

const ITEMS = [
	{label: 'Site 1', value: '1'},
	{label: 'Site 2', value: '2'},
];

const LABEL = 'Site';

const NAME = '_portletNamespace_sourceGroupId';

function getFormPicker({
	items = ITEMS,
	onChange = jest.fn(),
	value = '1',
} = {}) {
	return (
		<form aria-label="form">
			<span id={`${NAME}Label`}>{LABEL}</span>

			<FormPicker
				id={NAME}
				items={items}
				labelId={`${NAME}Label`}
				name={NAME}
				onChange={onChange}
				value={value}
			/>
		</form>
	);
}

function renderFormPicker(options = {}) {
	return render(getFormPicker(options));
}

describe('FormPicker', () => {
	it('lists the items as options', async () => {
		renderFormPicker();

		await userEvent.click(screen.getByRole('combobox'));

		expect(
			screen.getAllByRole('option').map((option) => option.textContent)
		).toEqual(['Site 1', 'Site 2']);
	});

	it('passes the value of the picked option to onChange', async () => {
		const onChange = jest.fn();

		renderFormPicker({onChange});

		await userEvent.click(screen.getByRole('combobox'));
		await userEvent.click(screen.getByRole('option', {name: 'Site 2'}));

		expect(onChange).toHaveBeenCalledWith('2');
	});

	it('posts the value under the field name', () => {
		renderFormPicker({value: '2'});

		expect(screen.getByRole('form')).toHaveFormValues({[NAME]: '2'});
	});

	it('keeps the name of its label while the menu is open', async () => {
		renderFormPicker();

		await userEvent.click(screen.getByRole('combobox'));

		expect(screen.getByRole('combobox')).toHaveAccessibleName(LABEL);
	});

	it('shows the label of the value in the portal tooltip', () => {
		const {rerender} = renderFormPicker();

		const picker = screen.getByRole('combobox');

		expect(picker).toHaveAttribute('data-title', 'Site 1');
		expect(picker).toHaveAttribute('data-tooltip-align', 'top');
		expect(picker).toHaveClass('lfr-portal-tooltip');

		rerender(getFormPicker({value: '2'}));

		expect(picker).toHaveAttribute('data-title', 'Site 2');
	});

	it('shows the translated placeholder when there are no items', () => {
		renderFormPicker({items: [], value: ''});

		expect(screen.getByRole('combobox')).toHaveTextContent(
			'select-an-option'
		);
	});
});
