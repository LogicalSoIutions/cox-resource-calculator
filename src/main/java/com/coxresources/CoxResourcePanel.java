package com.coxresources;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.plugins.raids.RaidRoom;
import net.runelite.client.plugins.raids.RoomType;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class CoxResourcePanel extends PluginPanel
{
	private static final int MAX_WANT = 500;
	private static final int TEXT_WIDTH = 170;
	private static final Color MUTED = new Color(0x8a8a8a);
	private static final Color GOOD = new Color(0x8fbc5a);
	private static final Color BAD = new Color(0xd9675d);
	private static final Color ACCENT = ColorScheme.BRAND_ORANGE;
	private static final Color CARD = ColorScheme.DARKER_GRAY_COLOR;
	private static final Color ROW_ALT = new Color(0x2a2a2a);

	private final JLabel status = new JLabel();
	private final JPanel roomsBox = card();
	private final JPanel potionTable = new JPanel(new GridBagLayout());
	private final JPanel ingredientsBox = card();
	private final JPanel notesBox = new JPanel();

	private final JSpinner levelSpinner = spinner(1, 1, 99);
	private final Map<CoxPotion, JSpinner> wantSpinners = new EnumMap<>(CoxPotion.class);
	private final Map<CoxPotion, JLabel> nameLabels = new EnumMap<>(CoxPotion.class);
	private final Map<CoxPotion, JLabel> raidLabels = new EnumMap<>(CoxPotion.class);
	private final Map<CoxPotion, JLabel> brewLabels = new EnumMap<>(CoxPotion.class);

	private RaidResources resources;
	private boolean levelEdited;
	private boolean settingLevel;

	CoxResourcePanel()
	{
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(new EmptyBorder(10, 10, 10, 10));

		JLabel title = new JLabel("CoX Resources");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		title.setAlignmentX(LEFT_ALIGNMENT);
		add(title);
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setAlignmentX(LEFT_ALIGNMENT);
		add(status);
		add(Box.createVerticalStrut(10));

		add(heading("Rooms"));
		add(roomsBox);
		add(Box.createVerticalStrut(10));

		add(heading("Potions"));
		add(buildPotionCard());
		add(Box.createVerticalStrut(10));

		add(heading("Ingredients to gather"));
		add(ingredientsBox);

		notesBox.setLayout(new BoxLayout(notesBox, BoxLayout.Y_AXIS));
		notesBox.setOpaque(false);
		notesBox.setAlignmentX(LEFT_ALIGNMENT);
		notesBox.setBorder(new EmptyBorder(6, 2, 0, 0));
		add(notesBox);

		setRaid(null, true);
	}

	void setRaid(List<RaidRoom> rooms, boolean ordered)
	{
		roomsBox.removeAll();
		if (rooms == null || rooms.isEmpty())
		{
			resources = null;
			status.setText("Not in a raid");
			status.setForeground(MUTED);
			roomsBox.add(small("Enter a raid to scout it.", MUTED));
		}
		else
		{
			resources = RaidResources.of(rooms);
			status.setText(ordered ? "Raid scouted" : "Raid scouted · room order unknown");
			status.setForeground(GOOD);

			JPanel chips = new JPanel(new GridLayout(0, 2, 4, 4));
			chips.setOpaque(false);
			chips.setAlignmentX(LEFT_ALIGNMENT);
			int i = 1;
			for (RaidRoom room : rooms)
			{
				RoomType t = room.getType();
				if (t == RoomType.START || t == RoomType.END || t == RoomType.EMPTY)
				{
					continue;
				}
				boolean drops = !RoomDrops.forRoom(room).isEmpty();
				chips.add(chip((ordered ? i++ + " " : "") + room.getName(), drops));
			}
			roomsBox.add(chips);
		}
		recalc();
		revalidate();
		repaint();
	}

	void setDetectedHerbloreLevel(int level)
	{
		if (!levelEdited)
		{
			settingLevel = true;
			levelSpinner.setValue(level);
			settingLevel = false;
		}
	}

	private JPanel buildPotionCard()
	{
		JPanel c = card();

		JPanel lvl = new JPanel(new BorderLayout(6, 0));
		lvl.setOpaque(false);
		lvl.setAlignmentX(LEFT_ALIGNMENT);
		lvl.add(plain("Herblore level", ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.CENTER);
		lvl.add(levelSpinner, BorderLayout.EAST);
		lvl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		levelSpinner.addChangeListener(e ->
		{
			if (!settingLevel)
			{
				levelEdited = true;
			}
			recalc();
		});
		c.add(lvl);
		c.add(Box.createVerticalStrut(8));

		potionTable.setOpaque(false);
		potionTable.setAlignmentX(LEFT_ALIGNMENT);
		int row = 0;
		addCell(header("Potion", SwingConstants.LEFT), 0, row, 1, null);
		addCell(header("Raid", SwingConstants.CENTER), 1, row, 0, null);
		addCell(header("Want", SwingConstants.CENTER), 2, row, 0, null);
		addCell(header("Brew", SwingConstants.RIGHT), 3, row, 0, null);

		for (CoxPotion p : CoxPotion.values())
		{
			row++;
			Color bg = row % 2 == 0 ? ROW_ALT : null;

			JLabel name = plain(p.getDisplayName(), Color.WHITE);
			name.setToolTipText(tooltip(p));
			nameLabels.put(p, name);

			JLabel raid = plain("–", MUTED);
			raid.setHorizontalAlignment(SwingConstants.CENTER);
			raidLabels.put(p, raid);

			JSpinner want = spinner(0, 0, MAX_WANT);
			want.addChangeListener(e -> recalc());
			wantSpinners.put(p, want);

			JLabel brew = new JLabel("0");
			brew.setFont(FontManager.getRunescapeBoldFont());
			brew.setHorizontalAlignment(SwingConstants.RIGHT);
			brewLabels.put(p, brew);

			addCell(name, 0, row, 1, bg);
			addCell(raid, 1, row, 0, bg);
			addCell(want, 2, row, 0, bg);
			addCell(brew, 3, row, 0, bg);
		}
		c.add(potionTable);
		return c;
	}

	private void addCell(JComponent comp, int x, int y, double weight, Color bg)
	{
		JPanel cell = new JPanel(new BorderLayout());
		cell.setBorder(new EmptyBorder(2, 3, 2, 3));
		if (bg != null)
		{
			cell.setBackground(bg);
		}
		else
		{
			cell.setOpaque(false);
		}
		cell.add(comp, BorderLayout.CENTER);

		GridBagConstraints g = new GridBagConstraints();
		g.gridx = x;
		g.gridy = y;
		g.weightx = weight;
		g.fill = GridBagConstraints.BOTH;
		g.insets = new Insets(0, 0, 0, 0);
		potionTable.add(cell, g);
	}

	private void recalc()
	{
		if (wantSpinners.isEmpty())
		{
			return;
		}
		int level = (Integer) levelSpinner.getValue();
		Map<CoxPotion, Integer> want = new EnumMap<>(CoxPotion.class);
		Map<CoxPotion, Integer> dropped = new EnumMap<>(CoxPotion.class);
		for (CoxPotion p : CoxPotion.values())
		{
			want.put(p, (Integer) wantSpinners.get(p).getValue());
			dropped.put(p, resources == null ? 0 : resources.dropped(p));
		}
		PotionCalculator.Plan plan = PotionCalculator.plan(want, dropped);

		boolean tooLow = false;
		for (CoxPotion p : CoxPotion.values())
		{
			PotionTier tier = p.bestTier(level);
			nameLabels.get(p).setText(shortName(p) + (tier == null ? "" : tier.getSuffix()));
			nameLabels.get(p).setForeground(tier == null ? MUTED : Color.WHITE);

			int min = dropped.get(p);
			int max = resources == null ? 0 : resources.droppedMax(p);
			JLabel raid = raidLabels.get(p);
			raid.setText(max == 0 ? "–" : min == max ? String.valueOf(min) : min + "-" + max);
			raid.setForeground(max == 0 ? MUTED : GOOD);
			raid.setToolTipText(max == 0 ? null : "Guaranteed " + min + (max > min ? ", up to " + max : "") + " (+) from this raid");

			int n = plan.getBrew().get(p);
			JLabel brew = brewLabels.get(p);
			brew.setText(String.valueOf(n));
			if (n > 0 && tier == null)
			{
				tooLow = true;
				brew.setForeground(BAD);
				brew.setToolTipText("Needs Herblore " + p.getLevelMinus());
			}
			else
			{
				brew.setForeground(n > 0 ? ACCENT : MUTED);
				brew.setToolTipText(null);
			}
		}

		ingredientsBox.removeAll();
		boolean any = false;
		for (Ingredient ing : Ingredient.values())
		{
			int n = plan.getIngredients().getOrDefault(ing, 0);
			if (n == 0)
			{
				continue;
			}
			any = true;
			JPanel r = new JPanel(new BorderLayout(6, 0));
			r.setOpaque(false);
			r.setAlignmentX(LEFT_ALIGNMENT);
			r.setBorder(new EmptyBorder(2, 0, 2, 0));
			r.add(plain(ing.getDisplayName(), ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.CENTER);
			JLabel count = new JLabel(String.valueOf(n));
			count.setFont(FontManager.getRunescapeBoldFont());
			count.setForeground(Color.WHITE);
			r.add(count, BorderLayout.EAST);
			r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
			ingredientsBox.add(r);
		}
		if (!any)
		{
			ingredientsBox.add(small("Nothing to gather yet. Set how many potions you want.", MUTED));
		}

		notesBox.removeAll();
		if (tooLow)
		{
			notesBox.add(small("Red: your Herblore level is too low to brew it.", BAD));
		}
		if (plan.getBrew().get(CoxPotion.OVERLOAD) > 0)
		{
			notesBox.add(small("Brew includes the elder, twisted and kodai for overloads.", MUTED));
			if (CoxPotion.OVERLOAD.bestTier(level) == PotionTier.PLUS)
			{
				notesBox.add(small("Overload (+) needs (+) elder, twisted and kodai.", MUTED));
			}
		}
		if (resources != null)
		{
			notesBox.add(small("Raid drops are (+). Chance drops aren't counted.", MUTED));
		}

		revalidate();
		repaint();
	}

	private static String shortName(CoxPotion p)
	{
		switch (p)
		{
			case REVITALISATION:
				return "Revite";
			case PRAYER_ENHANCE:
				return "Enhance";
			case XERICS_AID:
				return "Xeric's aid";
			default:
				return p.getDisplayName();
		}
	}

	private static String tooltip(CoxPotion p)
	{
		String recipe = p == CoxPotion.OVERLOAD
			? "Noxifer + elder + twisted + kodai"
			: p.getHerb().getDisplayName() + " + " + p.getSecondary().getDisplayName();
		return "<html><b>" + p.getDisplayName() + "</b><br>" + p.getEffect() + "<br>" + recipe + "<br>Levels " + p.getLevelMinus() + " / "
			+ p.getLevelNormal() + " / " + p.getLevelPlus() + "</html>";
	}

	private static JPanel card()
	{
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setBackground(CARD);
		p.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 2, 0, 0, ACCENT.darker()),
			new EmptyBorder(8, 8, 8, 8)));
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	private static JLabel heading(String text)
	{
		JLabel l = new JLabel(text.toUpperCase());
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(ACCENT);
		l.setBorder(new EmptyBorder(0, 2, 4, 0));
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	private static JLabel header(String text, int align)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(MUTED);
		l.setHorizontalAlignment(align);
		return l;
	}

	private static JLabel small(String text, Color color)
	{
		JLabel l = new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + text + "</body></html>");
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(color);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	private static JLabel plain(String text, Color color)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(color);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	private static JLabel chip(String text, boolean highlight)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setOpaque(true);
		l.setBackground(highlight ? new Color(0x3d4a2c) : ColorScheme.DARK_GRAY_COLOR);
		l.setForeground(highlight ? Color.WHITE : MUTED);
		l.setBorder(new EmptyBorder(2, 6, 2, 6));
		l.setToolTipText(highlight ? "Drops potions" : null);
		return l;
	}

	private static JSpinner spinner(int value, int min, int max)
	{
		JSpinner s = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
		s.setPreferredSize(new Dimension(56, 22));
		return s;
	}
}
