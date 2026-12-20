package com.coxresources;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Ingredient
{
	GOLPAR("Golpar"),
	BUCHU("Buchu leaf"),
	NOXIFER("Noxifer"),
	STINKHORN("Stinkhorn mushroom"),
	ENDARKENED_JUICE("Endarkened juice"),
	CICELY("Cicely"),
	GOURD_VIAL("Water-filled gourd vial");

	private final String displayName;
}
