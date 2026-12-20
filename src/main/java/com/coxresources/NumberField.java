package com.coxresources;

import java.awt.Dimension;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * A plain text box that only takes whole numbers up to a maximum.
 */
class NumberField extends JTextField
{
	private final int max;
	private final int min;

	NumberField(int value, int min, int max, Runnable onChange)
	{
		super(String.valueOf(value), 4);
		this.min = min;
		this.max = max;
		setHorizontalAlignment(SwingConstants.RIGHT);
		setPreferredSize(new Dimension(46, 22));
		((AbstractDocument) getDocument()).setDocumentFilter(new DocumentFilter()
		{
			@Override
			public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr) throws BadLocationException
			{
				replace(fb, offset, 0, text, attr);
			}

			@Override
			public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException
			{
				String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
				String next = cur.substring(0, offset) + (text == null ? "" : text) + cur.substring(offset + length);
				if (next.isEmpty() || (next.matches("\\d{1,4}") && Integer.parseInt(next) <= NumberField.this.max))
				{
					super.replace(fb, offset, length, text, attrs);
				}
			}
		});
		getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				onChange.run();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				onChange.run();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				onChange.run();
			}
		});
		addFocusListener(new java.awt.event.FocusAdapter()
		{
			@Override
			public void focusLost(java.awt.event.FocusEvent e)
			{
				setValue(getValue());
			}

			@Override
			public void focusGained(java.awt.event.FocusEvent e)
			{
				selectAll();
			}
		});
	}

	int getValue()
	{
		String t = getText();
		return t.isEmpty() ? min : Math.max(min, Integer.parseInt(t));
	}

	void setValue(int v)
	{
		String s = String.valueOf(v);
		if (!s.equals(getText()))
		{
			setText(s);
		}
	}
}
