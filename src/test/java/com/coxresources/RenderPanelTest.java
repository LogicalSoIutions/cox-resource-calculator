package com.coxresources;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Map;
import javax.imageio.ImageIO;
import net.runelite.client.plugins.raids.RaidRoom;
import org.junit.Test;

public class RenderPanelTest
{
	@Test
	public void render() throws Exception
	{
		String out = System.getProperty("out");
		if (out == null)
		{
			return;
		}
		CoxResourcePanel p = new CoxResourcePanel();
		p.setDetectedHerbloreLevel(99);
		p.setRaid(Arrays.asList(RaidRoom.START, RaidRoom.TEKTON, RaidRoom.SCAVENGERS, RaidRoom.VASA, RaidRoom.FARMING,
			RaidRoom.ICE_DEMON, RaidRoom.VANGUARDS, RaidRoom.MUTTADILES, RaidRoom.THIEVING, RaidRoom.END), true);
		java.lang.reflect.Field f = CoxResourcePanel.class.getDeclaredField("wantSpinners");
		f.setAccessible(true);
		@SuppressWarnings("unchecked")
		Map<CoxPotion, NumberField> m = (Map<CoxPotion, NumberField>) f.get(p);
		m.get(CoxPotion.OVERLOAD).setValue(150);
		m.get(CoxPotion.XERICS_AID).setValue(12);
		p.setSize(242, 1000);
		layout(p);
		p.setSize(242, p.getPreferredSize().height);
		layout(p);
		BufferedImage img = new BufferedImage(242, p.getHeight(), BufferedImage.TYPE_INT_RGB);
		p.printAll(img.getGraphics());
		ImageIO.write(img, "png", new File(out));
	}

	private static void layout(java.awt.Container c)
	{
		c.doLayout();
		for (java.awt.Component k : c.getComponents())
		{
			if (k instanceof java.awt.Container)
			{
				layout((java.awt.Container) k);
			}
		}
	}
}
