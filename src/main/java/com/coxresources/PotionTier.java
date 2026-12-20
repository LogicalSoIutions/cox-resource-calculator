package com.coxresources;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PotionTier
{
	MINUS(" (-)"),
	NORMAL(""),
	PLUS(" (+)");

	private final String suffix;
}
