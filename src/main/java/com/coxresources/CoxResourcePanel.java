package com.coxresources;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.plugins.raids.RaidRoom;
import net.runelite.client.plugins.raids.RoomType;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class CoxResourcePanel extends PluginPanel
{
	private static final Color MUTED = ColorScheme.LIGHT_GRAY_COLOR.darker();
	private static final Color GOOD = new Color(0x8fbc5a);
	private static final Color BAD = new Color(0xc8625a);

	private final JPanel layoutBox = section();
	private final JPanel dropsBox = section();
	private final JPanel resultsBox = section();

	private final JSpinner levelSpinner = spinner(1, 1, 99);
	private final Map<Ingredient, JSpinner> stockSpinners = new EnumMap<>(Ingredient.class);

	private RaidResources resources;
	private boolean levelEdited;
	private boolean settingLevel;

	CoxResourcePanel()
	{
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(new EmptyBorder(8, 8, 8, 8));

		add(header("Raid layout"));
		add(layoutBox);
		add(Box.createVerticalStrut(10));
		add(header("Raid gives you"));
		add(dropsBox);
		add(Box.createVerticalStrut(10));
		add(header("Potion calculator"));
		add(buildInputs());
		add(Box.createVerticalStrut(6));
		add(resultsBox);

		setRaid(null, true);
		recalc();
	}

	void setRaid(List<RaidRoom> rooms, boolean ordered)
	{
		layoutBox.removeAll();
		dropsBox.removeAll();

		if (rooms == null || rooms.isEmpty())
		{
			resources = null;
			layoutBox.add(muted("Enter a raid to scout it."));

			dropsBox.add(muted("No raid scouted yet."));
		}
		else
		{
			resources = RaidResources.of(rooms);
			if (!ordered)
			{
				layoutBox.add(muted("Rooms found (order unknown):"));
			}
			int i = 1;
			for (RaidRoom room : rooms)
			{
				if (room.getType() == RoomType.START || room.getType() == RoomType.END || room.getType() == RoomType.EMPTY)
				{
					continue;
				}
				JLabel l = new JLabel((ordered ? i++ + ". " : "• ") + room.getName() + "  ·  " + room.getType().getName());
				l.setForeground(dropsFrom(room) ? Color.WHITE : MUTED);
				layoutBox.add(l);
			}

			if (resources.getTotals().isEmpty())
			{
				dropsBox.add(muted("No potion drops in this layout."));
			}
			for (Map.Entry<String, RaidResources.Range> e : resources.getTotals().entrySet())
			{
				RaidResources.Range r = e.getValue();
				String amount = r.min == r.max ? String.valueOf(r.min) : r.min + " – " + r.max;
				dropsBox.add(row(e.getKey(), amount, Color.WHITE));
			}
			if (rooms.contains(RaidRoom.SCAVENGERS))
			{
				dropsBox.add(Box.createVerticalStrut(4));
				dropsBox.add(sub("Per scavenger kill (respawns)"));
				int pct = (int) Math.round(RoomDrops.SCAV_SECONDARY_CHANCE * 100);
				dropsBox.add(muted(pct + "% chance of all three:"));
				dropsBox.add(muted("3–11 stinkhorn, 5–14 juice, 3–6 cicely"));
			}
			if (rooms.contains(RaidRoom.VANGUARDS))
			{
				dropsBox.add(muted("Vanguards: 1/3 chance of an overload."));
			}
			dropsBox.add(muted("Herbs come from the farming rooms."));
		}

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

	private static boolean dropsFrom(RaidRoom room)
	{
		return !RoomDrops.forRoom(room).isEmpty();
	}

	private JPanel buildInputs()
	{
		JPanel p = section();

		p.add(row("Herblore level", levelSpinner));
		levelSpinner.addChangeListener(e ->
		{
			if (!settingLevel)
			{
				levelEdited = true;
			}
			recalc();
		});

		for (Ingredient ing : Ingredient.values())
		{
			JSpinner s = spinner(ing == Ingredient.GOURD_VIAL ? 20 : 0, 0, 999);
			s.addChangeListener(e -> recalc());
			stockSpinners.put(ing, s);
			p.add(row(ing.getDisplayName(), s));
		}

		JPanel buttons = new JPanel(new GridLayout(1, 2, 4, 0));
		buttons.setBackground(ColorScheme.DARK_GRAY_COLOR);
		buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
		JButton fill = new JButton("Fill from raid");
		fill.setToolTipText("Set the secondaries to the guaranteed amounts from this raid");
		fill.addActionListener(e -> fillFromRaid());
		JButton clear = new JButton("Clear");
		clear.addActionListener(e -> stockSpinners.forEach((ing, s) -> s.setValue(ing == Ingredient.GOURD_VIAL ? 20 : 0)));
		buttons.add(fill);
		buttons.add(clear);
		buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		p.add(Box.createVerticalStrut(4));
		p.add(buttons);
		return p;
	}

	private void fillFromRaid()
	{
		if (resources == null)
		{
			return;
		}
		stockSpinners.get(Ingredient.STINKHORN).setValue(resources.min(Ingredient.STINKHORN));
		stockSpinners.get(Ingredient.ENDARKENED_JUICE).setValue(resources.min(Ingredient.ENDARKENED_JUICE));
		stockSpinners.get(Ingredient.CICELY).setValue(resources.min(Ingredient.CICELY));
	}

	private void recalc()
	{
		int level = (Integer) levelSpinner.getValue();
		Map<Ingredient, Integer> stock = new EnumMap<>(Ingredient.class);
		stockSpinners.forEach((ing, s) -> stock.put(ing, (Integer) s.getValue()));
		PotionCalculator.Result result = PotionCalculator.calculate(stock);

		resultsBox.removeAll();
		resultsBox.add(sub("Best tier and most you can make"));
		for (CoxPotion p : CoxPotion.values())
		{
			PotionTier tier = p.bestTier(level);
			if (tier == null)
			{
				resultsBox.add(row(p.getDisplayName(), "needs " + p.getLevelMinus(), BAD));
				continue;
			}
			int n = result.getMaxAlone().get(p);
			String recipe = p == CoxPotion.OVERLOAD
				? "Noxifer + elder, twisted, kodai"
				: p.getHerb().getDisplayName() + " + " + p.getSecondary().getDisplayName();
			JPanel r = row(p.nameWithTier(tier), "x" + n, n > 0 ? GOOD : MUTED);
			r.setToolTipText(p.getEffect() + ": " + recipe + tierLevels(p));
			resultsBox.add(r);
		}

		resultsBox.add(Box.createVerticalStrut(8));
		resultsBox.add(sub("Overloads first, then leftovers"));
		PotionTier ovlTier = CoxPotion.OVERLOAD.bestTier(level);
		if (ovlTier == null)
		{
			resultsBox.add(muted("Overloads need Herblore " + CoxPotion.OVERLOAD.getLevelMinus() + "."));
		}
		else
		{
			resultsBox.add(row(CoxPotion.OVERLOAD.nameWithTier(ovlTier), "x" + result.getOverloads(), GOOD));
			if (ovlTier == PotionTier.PLUS)
			{
				resultsBox.add(muted("Overload (+) needs (+) elder, twisted, kodai."));
			}
		}
		for (CoxPotion p : CoxPotion.values())
		{
			if (p == CoxPotion.OVERLOAD || p.bestTier(level) == null)
			{
				continue;
			}
			int n = result.getMaxFromLeftover().get(p);
			if (n > 0)
			{
				resultsBox.add(row("  then " + p.nameWithTier(p.bestTier(level)), "up to " + n, Color.WHITE));
			}
		}
		resultsBox.add(muted("Leftover potions share herbs; pick a mix."));

		resultsBox.revalidate();
		resultsBox.repaint();
	}

	private static String tierLevels(CoxPotion p)
	{
		return "  (levels " + p.getLevelMinus() + " / " + p.getLevelNormal() + " / " + p.getLevelPlus() + ")";
	}

	private static JPanel section()
	{
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		p.setBorder(new EmptyBorder(6, 8, 6, 8));
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	private static JLabel header(String text)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeBoldFont());
		l.setForeground(ColorScheme.BRAND_ORANGE);
		l.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	private static JLabel sub(String text)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	private static JLabel muted(String text)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(MUTED);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	private static JPanel row(String left, String right, Color rightColor)
	{
		JLabel r = new JLabel(right);
		r.setForeground(rightColor);
		return row(left, r);
	}

	private static JPanel row(String left, Component right)
	{
		JPanel p = new JPanel(new BorderLayout(6, 0));
		p.setOpaque(false);
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		p.setBorder(new EmptyBorder(1, 0, 1, 0));
		JLabel l = new JLabel(left);
		l.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		p.add(l, BorderLayout.CENTER);
		p.add(right, BorderLayout.EAST);
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, right.getPreferredSize().height + 2));
		return p;
	}

	private static JSpinner spinner(int value, int min, int max)
	{
		JSpinner s = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
		s.setPreferredSize(new Dimension(64, 22));
		return s;
	}
}
