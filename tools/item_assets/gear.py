from . import gear_accessories, gear_armor, gear_weapons
from .gear_weapons import render_states, weapon_style

SLOT_ACCESSORIES = {"accessory", "charm", "boxing"}


def render(item):
    match item["category"]:
        case "armor":
            return gear_armor.render(item)
        case category if category in SLOT_ACCESSORIES:
            return gear_accessories.render(item)
        case _:
            return gear_weapons.render(item)


def palette_for(item):
    match item["category"]:
        case "armor":
            return gear_armor.armor_spec(item)[0].palette
        case category if category in SLOT_ACCESSORIES:
            return gear_accessories.accessory_style(item)[0].palette
        case _:
            return weapon_style(item).palette


def render_worn(item):
    return gear_armor.render_worn(item)
