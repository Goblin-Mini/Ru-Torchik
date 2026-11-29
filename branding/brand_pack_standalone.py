#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""РУ-ТОРЧИК — standalone-генератор полного бренд-пакета для Android TV.

НАЗНАЧЕНИЕ
    Собирает все графические и Android-ресурсы приложения из одного
    векторного знака: пятиугольный щит знака качества СССР + серп и молот.
    Скрипт не требует Android Studio и не зависит от конкретного проекта:
    на выходе получается готовая папка `android/res/`, которую можно
    скопировать в `app/src/main/res/`.

ЦЕЛЕВАЯ ОС
    Android 6+ (minSdk 23), targetSdk 35.
    Для Android 6–7.1 генерируются обычные PNG-иконки.
    Adaptive icon подхватывается с Android 8 (API 26).
    Monochrome-слой — с Android 13 (API 33).
    TV-баннер обязателен для появления приложения в Android TV лончере.

ЧТО ГЕНЕРИРУЕТСЯ
    brand/svg/
        icon-square.svg — квадратная иконка-мастер; из неё растеризуются store/legacy PNG.
        icon-round.svg — круглая иконка-мастер; источник roundIcon и превью.
        icon-fullbleed.svg — иконка без полей/прозрачности; для store и adaptive-фона.
        icon-monochrome.svg — одноцветный знак; для Android 13+ themed icons.
        adaptive-background.svg — фон adaptive icon 108dp; кладётся в ic_launcher_background.
        adaptive-foreground.svg — передний слой adaptive icon 108dp; знак в safe zone.
        adaptive-monochrome.svg — monochrome-слой adaptive icon; Android 13+.
        tv-banner.svg — TV-баннер 1280×720; источник drawable-*/tv_banner.
        tv-banner-notext.svg — тот же баннер без текста; для локализаций/оверлеев.
        feature-graphic.svg — feature 1024×500; Google Play.
        splash-tv.svg — splash 1920×1080; источник tv_splash.
    brand/png/
        icon-square-1024.png — квадратная иконка 1024; store/превью/документация.
        icon-round-1024.png — круглая иконка 1024; store/превью.
        icon-fullbleed-1024.png — иконка без полей 1024; store/adaptive.
        icon-monochrome-1024.png — monochrome 1024; проверка themed icons.
        tv-banner-1280x720.png — TV-баннер для превью/Play; в APK — drawable.
        tv-banner-320x180.png — уменьшенный TV-баннер для превью/README.
        feature-graphic-1024x500.png — feature для Google Play.
        splash-tv-1920x1080.png — splash PNG; Android drawable-nodpi/tv_splash.
    android/res/
        mipmap-mdpi…xxxhdpi/ic_launcher.png — legacy-иконка Android 6–7.1 (48–192 px), android:icon.
        mipmap-mdpi…xxxhdpi/ic_launcher_round.png — legacy круглая, android:roundIcon.
        mipmap-mdpi…xxxhdpi/ic_launcher_background.png — фон adaptive icon; только Android 8+.
        mipmap-mdpi…xxxhdpi/ic_launcher_foreground.png — передний слой adaptive; знак в safe zone.
        mipmap-mdpi…xxxhdpi/ic_launcher_monochrome.png — monochrome для Android 13+ themed icons.
        mipmap-anydpi-v26/ic_launcher.xml — adaptive icon Android 8+; ссылается на background/foreground.
        mipmap-anydpi-v26/ic_launcher_round.xml — adaptive для android:roundIcon.
        mipmap-anydpi-v26/app_icon.xml — adaptive-алиас для app_icon.
        mipmap-anydpi-v33/ic_launcher.xml — adaptive + monochrome Android 13+.
        mipmap-anydpi-v33/ic_launcher_round.xml — то же для roundIcon.
        mipmap-anydpi-v33/app_icon.xml — то же для app_icon.
        drawable-mdpi…xxxhdpi/tv_banner.[png|webp] — TV-баннер для android:banner по плотностям.
        drawable-nodpi/tv_banner.[png|webp] — резервный TV-баннер без плотности.
        drawable-nodpi/tv_splash.png — полноэкранный splash; android:windowBackground.
        mipmap-nodpi/app_icon.png — универсальная иконка для внутренних экранов/витрин.
        mipmap-nodpi/app_logo.png — круглый логотип для внутренних экранов.
        mipmap-nodpi/app_banner.png — внутренний баннер 320×180.
        mipmap-nodpi/app_logo_none.png — баннер без текста для оверлеев/фонов.
        values/colors.xml — цвета бренда для Android-приложения.
        values/strings.xml — строка app_name для манифеста/лончера.
    android/
        AndroidManifest-snippet.xml — фрагмент манифеста: minSdk 23, leanback,
            banner, icon, roundIcon, LAUNCHER + LEANBACK_LAUNCHER.
        AndroidTheme-splash.xml — тема splash: windowBackground=@drawable/tv_splash,
            fullscreen.
        README.md — совместимость Android 6–7.1 / 8+ / 13+ и инструкция подключения.
    playstore/
        icon-512.png — иконка 512×512 для карточки Google Play.
        feature-graphic-1024x500.png — feature graphic для Google Play.
        tv-banner-1280x720.png — TV-баннер для Google Play; только PNG/JPEG, не WebP.
    brand/brand-sheet.html — витрина: знак, палитра, размеры, баннер, feature, splash, правила.
    brand/ASSETS.md — таблица «файл → назначение» для всех сгенерированных ресурсов.
    ru-torchik-brand-pack.zip — автоматический архив всего сета рядом с папкой проекта.

ВХОДНЫЕ ДАННЫЕ
    Геометрия знака, пути щита, серпа и молота и параметры градиента
    уже встроены в этот файл. Внешние SVG и папка source/ не нужны.
    Нужен только Arial Black (BRAND_FONT=/path/to/ariblk.ttf).

ЗАВИСИМОСТИ
    pip install -r requirements.txt
    cairosvg, Pillow, fonttools.

ЗАПУСК
    python brand_pack.py
        TV-баннеры в PNG.

    python brand_pack.py --webp
        TV-баннеры в WebP q95; PNG остаётся только в playstore/.

    python brand_pack.py --webp --webp-quality 90
        То же, но с настраиваемым качеством WebP.

ОСОБЕННОСТИ ДИЗАЙНА
    - Баннер: red-classic (#D21B26 → #8E0710 → #3A0206),
      золотые дефис и подчёркивание.
    - Иконки: знак максимально увеличен (square 880, round 820,
      fullbleed 940 из 1024), adaptive-слои остаются в safe zone.
    - Splash: 1920×1080, safe zone 5% (96 px), знак слева, текст справа.
    - Все плашки и splash без скруглённых углов; скругления только
      у самих app-иконок, где это часть формы иконки.

ВАЖНО
    Скрипт перезаписывает сгенерированные папки brand/, android/, playstore/
    и архив рядом с проектом. Не храните в них ручные правки — правьте
    генератор.
"""

from __future__ import annotations

import argparse
import html
import io
import math
import os
import sys
from pathlib import Path

import cairosvg
from PIL import Image, PngImagePlugin
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parent

# --- Встроенная геометрия знака (standalone-версия) ---
_OUTER = """M10.1421 261.201c69.0875,-98.7251 239.374,-218.257 332.495,-248.266 115.603,33.9962 289.122,164.266 347.265,242.953 1.67421,120.484 -66.4628,326.765 -124.459,405.566 -114.677,36.9825 -336.254,32.0043 -426.473,-2.67702 -70.3428,-97.8288 -131.271,-299.758 -128.83,-397.574l0.00241142 -0.00172244z"""
_INNER = """M36.3456 270.63584c66.1207,-82.8622 173.326,-171.36 307.7,-231.46 99.6229,36.2495 221.944,118.102 321.764,226.292 -5.19488,105.884 -42.5939,244.215 -116.461,371.548 -102.741,26.1277 -249.527,35.1488 -392.94,1.92879 -56.3524,-89.7929 -107.742,-221.617 -120.063,-368.31l0.00137795 0.00103346z"""
_HAMMER = """m 157.54301,922.36336 -16.97149,16.9707 -45.256019,45.2539 -56.570993,56.57034 62.227502,62.2246 56.571,-56.5684 299.82842,299.8124 a 32.001491,31.999993 0 0 0 45.25601,0 32.001491,31.999993 0 0 0 0,-45.2539 l -299.82646,-299.8143 16.9715,-16.97074 50.91448,-50.91015 z"""
_SICKLE = """m 255.989,844.0001 c 0,0 168.00781,127.99997 168.00783,256 C 423.99684,1164 367.99425,1236 271.98975,1236 c -64.00296,0 -104.24119,-47.7637 -104.24119,-47.7637 l -11.31302,11.3125 a 16.000745,15.999996 0 0 0 -22.62801,0 16.000745,15.999996 0 0 0 -2.47863,3.2227 32.001491,31.999993 0 0 0 -31.464359,8.0918 32.001491,31.999993 0 0 0 -9.330512,21.5449 C 65.101725,1246.1605 22.969246,1272.9834 4.2643862,1308 l 0.029298,0.029 A 32.001491,31.999993 0 0 0 4.2643862,1340 32.001491,31.999993 0 0 0 47.979313,1351.7129 c 35.025561,-18.708 61.854737,-60.8518 75.605087,-86.2813 a 32.001491,31.999993 0 0 0 21.53616,-9.3144 32.001491,31.999993 0 0 0 7.93201,-13.2012 c 24.51647,23.0544 71.44493,57.084 134.93792,57.084 96.00451,0 200.00932,-72 200.00932,-199.9999 0,-160.00002 -232.01081,-256 -232.01081,-256 z"""
_FIELD_STOPS = """      <stop offset="0" stop-color="#EB4248"/>
      <stop offset="0.32" stop-color="#CE111A"/>
      <stop offset="0.68" stop-color="#71050C"/>
      <stop offset="1" stop-color="#410106"/>"""


class _EmbeddedEmblem:
    INNER_TRANSFORM = "translate(350 350) scale(0.94) translate(-350 -350)"
    SYMBOL_SCALE = 0.76
    SYMBOL_TX = 140.0
    SYMBOL_TY = 126.0
    FIELD_RADIUS = 0.94

    @staticmethod
    def quality_paths():
        return _OUTER, _INNER

    @staticmethod
    def hammer_paths():
        return _HAMMER, _SICKLE

    @staticmethod
    def field_stops():
        return _FIELD_STOPS


eq = _EmbeddedEmblem()

SVG_DIR = ROOT / "brand" / "svg"
PNG_DIR = ROOT / "brand" / "png"
PLAY_DIR = ROOT / "playstore"
RES_DIR = ROOT / "android" / "res"

W = 1024.0
FONT_NARROW = "C:/Windows/Fonts/ariblk.ttf"
FONT_TEXT = "C:/Windows/Fonts/ariblk.ttf"

MIN_SDK = 23
TARGET_SDK = 35

BG_DEEP = "#120508"
BG = "#5A0308"
BG_HI = "#4A1018"
GOLD_HI = "#FFF0A8"
GOLD = "#FFD24A"
GOLD_LO = "#E39B12"
GOLD_SH = "#A85F08"
CREAM = "#FFF3D6"
RED = "#D4131B"
RED_DEEP = "#560208"
BANNER_BG_HI = "#D21B26"
BANNER_BG = "#8E0710"
BANNER_BG_DEEP = "#3A0206"

NAME = "РУ-ТОРЧИК"
HEAD, DASH, TAIL = "РУ", "-", "ТОРЧИК"
TRACKING = -0.008
TAGLINE = "СМОТРИ БЕСПЛАТНО"
TAG_TRACKING = 11 / 33


def n(value: float) -> str:
    if abs(value - round(value)) < 0.005:
        return str(int(round(value)))
    return f"{value:.2f}".rstrip("0").rstrip(".")


def circle_path(cx: float, cy: float, r: float) -> str:
    return (
        f"M{n(cx - r)},{n(cy)}"
        f"A{n(r)},{n(r)} 0 1,1 {n(cx + r)},{n(cy)}"
        f"A{n(r)},{n(r)} 0 1,1 {n(cx - r)},{n(cy)}Z"
    )


def rrect_path(x: float, y: float, w: float, h: float, r: float) -> str:
    if r <= 0:
        return f"M{n(x)},{n(y)}H{n(x + w)}V{n(y + h)}H{n(x)}Z"
    r = min(r, w / 2, h / 2)
    k = 0.5523 * r
    return (
        f"M{n(x + r)},{n(y)}H{n(x + w - r)}"
        f"C{n(x + w - r + k)},{n(y)} {n(x + w)},{n(y + r - k)} {n(x + w)},{n(y + r)}"
        f"V{n(y + h - r)}"
        f"C{n(x + w)},{n(y + h - r + k)} {n(x + w - r + k)},{n(y + h)} {n(x + w - r)},{n(y + h)}"
        f"H{n(x + r)}"
        f"C{n(x + r - k)},{n(y + h)} {n(x)},{n(y + h - r + k)} {n(x)},{n(y + h - r)}"
        f"V{n(y + r)}"
        f"C{n(x)},{n(y + r - k)} {n(x + r - k)},{n(y)} {n(x + r)},{n(y)}Z"
    )


def svg_doc(body: str, w: float, h: float, defs: str, viewbox: tuple | None = None) -> str:
    vb = viewbox or (0, 0, w, h)
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{n(w)}" height="{n(h)}" '
        f'viewBox="{n(vb[0])} {n(vb[1])} {n(vb[2])} {n(vb[3])}">\n'
        f"  <defs>\n{defs}\n  </defs>\n{body}\n</svg>\n"
    )


def emblem_defs(prefix: str = "") -> str:
    stops = eq.field_stops()
    return f'''    <linearGradient id="gold{prefix}" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="{GOLD_HI}"/>
      <stop offset="0.32" stop-color="{GOLD}"/>
      <stop offset="0.72" stop-color="{GOLD_LO}"/>
      <stop offset="1" stop-color="#B26708"/>
    </linearGradient>
    <radialGradient id="field{prefix}" cx="0.5" cy="0.5" r="{eq.FIELD_RADIUS}">
{stops}
    </radialGradient>
    <filter id="blur8{prefix}" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="8"/>
    </filter>
    <filter id="blur4{prefix}" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="4"/>
    </filter>'''


def emblem_group(cx: float, cy: float, size: float, prefix: str = "",
                 with_shadow: bool = True) -> str:
    outer, inner = eq.quality_paths()
    hammer, sickle = eq.hammer_paths()
    s = size / 700.0
    shadow = ""
    if with_shadow:
        shadow = f'''
      <g transform="translate(7 9)" opacity="0.45" filter="url(#blur8{prefix})">
        <g transform="translate({eq.SYMBOL_TX} {eq.SYMBOL_TY}) scale({eq.SYMBOL_SCALE})">
          <g transform="translate(18.000002,-824.0001)" fill="#2A0508">
            <path d="{sickle}"/><path d="{hammer}"/>
          </g>
        </g>
      </g>'''
    return f'''<g transform="translate({n(cx)} {n(cy)}) scale({s:.6f}) translate(-350 -350)">
      <path d="{outer}" fill="url(#gold{prefix})" stroke="{GOLD_SH}" stroke-width="2"/>
      <path d="{inner}" transform="{eq.INNER_TRANSFORM}" fill="url(#field{prefix})" stroke="{GOLD_SH}" stroke-width="2"/>
      {shadow}
      <g transform="translate({eq.SYMBOL_TX} {eq.SYMBOL_TY}) scale({eq.SYMBOL_SCALE})">
        <g transform="translate(18.000002,-824.0001)" fill="url(#gold{prefix})" stroke="{GOLD_SH}" stroke-width="7" stroke-linejoin="round">
          <path d="{sickle}"/><path d="{hammer}"/>
        </g>
      </g>
      <path d="M18 258 C86 152 220 56 342 22" fill="none" stroke="#FFF6B0" stroke-width="6" opacity="0.28" filter="url(#blur4{prefix})" stroke-linecap="round"/>
    </g>'''


def bg_defs(prefix: str = "", hi: str | None = None, mid: str | None = None,
            deep: str | None = None) -> str:
    hi = hi or BG_HI
    mid = mid or BG
    deep = deep or BG_DEEP
    return f'''    <radialGradient id="bg{prefix}" cx="0.30" cy="0.24" r="1.05">
      <stop offset="0" stop-color="{hi}"/>
      <stop offset="0.52" stop-color="{mid}"/>
      <stop offset="1" stop-color="{deep}"/>
    </radialGradient>
    <radialGradient id="glow{prefix}" cx="0.24" cy="0.36" r="0.55">
      <stop offset="0" stop-color="#FF7A45" stop-opacity="0.28"/>
      <stop offset="0.55" stop-color="{RED}" stop-opacity="0.12"/>
      <stop offset="1" stop-color="{RED}" stop-opacity="0"/>
    </radialGradient>'''


def shape_path(shape: str) -> str:
    if shape == "round":
        return circle_path(W / 2, W / 2, W / 2)
    if shape == "full":
        return rrect_path(0, 0, W, W, 0)
    return rrect_path(0, 0, W, W, 232)


def icon_svg(shape: str = "square", prefix: str = "i") -> str:
    size = {"square": 880, "round": 820, "full": 940}[shape]
    defs = (f'    <clipPath id="clip{prefix}"><path d="{shape_path(shape)}"/></clipPath>\n'
            + bg_defs(prefix) + emblem_defs(prefix))
    body = f'''  <g clip-path="url(#clip{prefix})">
    <path d="{shape_path(shape)}" fill="url(#bg{prefix})"/>
    {emblem_group(512, 512, size, prefix)}
  </g>'''
    return svg_doc(body, W, W, defs)


def monochrome_svg(prefix: str = "m", canvas: float = W, viewbox: tuple | None = None) -> str:
    outer, inner = eq.quality_paths()
    hammer, sickle = eq.hammer_paths()
    size = 880 if canvas == W else 880
    s = size / 700.0
    body = f'''  <g transform="translate(512 512) scale({s:.6f}) translate(-350 -350)">
    <path d="{outer} {inner}" fill="#FFFFFF" fill-rule="evenodd"/>
    <g transform="translate({eq.SYMBOL_TX} {eq.SYMBOL_TY}) scale({eq.SYMBOL_SCALE})">
      <g transform="translate(18.000002,-824.0001)" fill="#FFFFFF">
        <path d="{sickle}"/><path d="{hammer}"/>
      </g>
    </g>
  </g>'''
    return svg_doc(body, canvas, canvas, "", viewbox=viewbox)


def adaptive_bg_svg(prefix: str = "ab") -> str:
    body = f'''  <g>
    <path d="{rrect_path(0, 0, W, W, 0)}" fill="url(#bg{prefix})"/>
  </g>'''
    return svg_doc(body, 108, 108, bg_defs(prefix), viewbox=(0, 0, W, W))


def adaptive_fg_svg(prefix: str = "af") -> str:
    body = emblem_group(512, 512, 600, prefix, with_shadow=False)
    return svg_doc(body, 108, 108, emblem_defs(prefix), viewbox=(0, 0, W, W))


def adaptive_mono_svg(prefix: str = "am") -> str:
    outer, inner = eq.quality_paths()
    hammer, sickle = eq.hammer_paths()
    body = f'''  <g transform="translate(512 512) scale(0.857143) translate(-350 -350)">
    <path d="{outer} {inner}" fill="#FFFFFF" fill-rule="evenodd"/>
    <g transform="translate({eq.SYMBOL_TX} {eq.SYMBOL_TY}) scale({eq.SYMBOL_SCALE})">
      <g transform="translate(18.000002,-824.0001)" fill="#FFFFFF">
        <path d="{sickle}"/><path d="{hammer}"/>
      </g>
    </g>
  </g>'''
    return svg_doc(body, 108, 108, "", viewbox=(0, 0, W, W))


class Face:
    def __init__(self, font_path: str):
        self.font = TTFont(font_path)
        self.glyphset = self.font.getGlyphSet()
        self.cmap = self.font.getBestCmap()
        self.upm = self.font["head"].unitsPerEm
        self.hmtx = self.font["hmtx"]
        self.cache: dict[str, tuple[str, int]] = {}

    def cap_units(self) -> float:
        try:
            value = self.font["OS/2"].sCapHeight
            if value:
                return value
        except Exception:
            pass
        try:
            return self.font["glyf"][self.cmap[ord("H")]].yMax
        except Exception:
            return self.upm * 0.72

    def size_for_cap(self, cap: float) -> float:
        return cap * self.upm / self.cap_units()

    def cap_height(self, size: float) -> float:
        return self.cap_units() * size / self.upm

    def left_bearing(self, text: str, size: float) -> float:
        gname = self.cmap.get(ord(text[0]))
        if not gname:
            return 0.0
        try:
            return self.font["glyf"][gname].xMin * size / self.upm
        except Exception:
            return 0.0

    def glyph(self, ch: str) -> tuple[str, int]:
        if ch in self.cache:
            return self.cache[ch]
        gname = self.cmap.get(ord(ch))
        if gname is None:
            raise KeyError(ch)
        pen = SVGPathPen(self.glyphset, ntos=lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
        self.glyphset[gname].draw(pen)
        advance = self.hmtx[gname][0]
        self.cache[ch] = (pen.getCommands(), advance)
        return self.cache[ch]

    def measure(self, text: str, size: float, tracking: float = 0.0) -> float:
        scale = size / self.upm
        total = 0.0
        for ch in text:
            _, advance = self.glyph(ch)
            total += advance * scale + tracking * size
        return total - tracking * size if text else 0.0

    def path(self, text: str, size: float, x: float, y: float,
             tracking: float = 0.0, scale_y: float = 1.0) -> str:
        scale = size / self.upm
        parts: list[str] = []
        cursor = x
        for ch in text:
            d, advance = self.glyph(ch)
            if d:
                pen = SVGPathPen(self.glyphset, ntos=lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
                tp = TransformPen(pen, (scale, 0, 0, -scale * scale_y, cursor, y))
                self.glyphset[self.cmap[ord(ch)]].draw(tp)
                parts.append(pen.getCommands())
            cursor += advance * scale + tracking * size
        return " ".join(parts)

    def fit(self, text: str, target_w: float, tracking: float = 0.0) -> float:
        return 1000.0 * target_w / self.measure(text, 1000.0, tracking)


def wordmark(face: Face, x: float, baseline: float, size: float,
             cap: float, scale_y: float = 1.0, dash_color: str = RED) -> str:
    w_head = face.measure(HEAD, size, TRACKING)
    dash_w = 0.40 * size
    dash_h = 0.155 * size
    gap = 0.13 * size
    dash_x = x + w_head + gap
    tail_x = dash_x + dash_w + gap
    dash_y = baseline - cap * 0.5 - dash_h / 2
    return (
        f'<path d="{face.path(HEAD, size, x, baseline, TRACKING, scale_y)}" fill="{CREAM}"/>'
        f'<rect x="{n(dash_x)}" y="{n(dash_y)}" width="{n(dash_w)}" height="{n(dash_h)}" rx="{n(dash_h / 2)}" fill="{dash_color}"/>'
        f'<path d="{face.path(TAIL, size, tail_x, baseline, TRACKING, scale_y)}" fill="{CREAM}"/>'
    )


def banner_svg(with_text: bool = True, prefix: str = "b", accent: str = RED,
               bg_hi: str | None = None, bg_mid: str | None = None,
               bg_deep: str | None = None) -> str:
    w, h = 1280, 720
    defs = bg_defs(prefix, bg_hi, bg_mid, bg_deep) + emblem_defs(prefix)
    body = f'''  <g>
    <path d="{rrect_path(0, 0, w, h, 0)}" fill="url(#bg{prefix})"/>
    <path d="{circle_path(w * 0.24, h * 0.38, w * 0.50)}" fill="url(#glow{prefix})"/>
    {emblem_group(312, 378, 450, prefix)}
  </g>'''
    if with_text:
        face = Face(FONT_NARROW)
        x0 = 611
        target = w - x0 - w * 0.050
        cap = 67.0
        size = face.size_for_cap(cap)
        baseline = h * 0.5083
        scale_y = 1.0
        text = wordmark(face, x0 - face.left_bearing(HEAD, size), baseline, size, cap, scale_y, accent)

        tag_face = Face(FONT_TEXT)
        tag_text = TAGLINE.upper()
        tag_size = 33.0
        tag_base = h * 0.6208
        tag_path = tag_face.path(tag_text, tag_size, 0, 0, TAG_TRACKING, scale_y=1.0)
        tag_w = tag_face.measure(tag_text, tag_size, TAG_TRACKING)
        body += f'''  <g>
    {text}
    <g transform="translate({n(x0 - 5 - tag_face.left_bearing(tag_text, tag_size))} {n(tag_base)})">
      <path d="{tag_path}" fill="#FFD98A"/>
    </g>
    <path d="{rrect_path(x0 - 5, h * 0.6514, tag_w, h * 0.0104, h * 0.0052)}" fill="{accent}"/>
  </g>'''
    return svg_doc(body, w, h, defs)


def feature_svg(prefix: str = "f", accent: str = RED,
                bg_hi: str | None = None, bg_mid: str | None = None,
                bg_deep: str | None = None) -> str:
    w, h = 1024, 500
    defs = bg_defs(prefix, bg_hi, bg_mid, bg_deep) + emblem_defs(prefix)
    body = f'''  <g>
    <path d="{rrect_path(0, 0, w, h, 0)}" fill="url(#bg{prefix})"/>
    <path d="{circle_path(w * 0.18, h * 0.42, w * 0.44)}" fill="url(#glow{prefix})"/>
    {emblem_group(178, 262, 300, prefix)}
  </g>'''
    face = Face(FONT_NARROW)
    x0 = 386
    target = w - x0 - 48
    cap = 65.0
    size = face.size_for_cap(cap)
    baseline = h * 0.520
    scale_y = 1.0
    text = wordmark(face, x0 - face.left_bearing(HEAD, size), baseline, size, cap, scale_y, accent)

    tag_face = Face(FONT_TEXT)
    tag_text = TAGLINE.upper()
    tag_size = 30.0
    tag_base = h * 0.720
    tag_path = tag_face.path(tag_text, tag_size, 0, 0, TAG_TRACKING, scale_y=1.0)
    tag_w = tag_face.measure(tag_text, tag_size, TAG_TRACKING)
    body += f'''  <g>
    {text}
    <g transform="translate({n(x0 - 5 - tag_face.left_bearing(tag_text, tag_size))} {n(tag_base)})">
      <path d="{tag_path}" fill="#FFD98A"/>
    </g>
    <path d="{rrect_path(x0, h * 0.764, tag_w, h * 0.012, h * 0.006)}" fill="{accent}"/>
  </g>'''
    return svg_doc(body, w, h, defs)


def splash_svg(prefix: str = "sp") -> str:
    """Полноэкранный splash 1920×1080 для Android TV.

    Назначение: заставка при холодном старте приложения на ТВ 16:9.
    Композиция повторяет TV-плашку: знак слева, имя и слоган справа.
    Безопасная зона — 5% (96 px) от краёв.
    """
    w, h = 1920, 1080
    defs = bg_defs(prefix, BANNER_BG_HI, BANNER_BG, BANNER_BG_DEEP) + emblem_defs(prefix)
    body = f'''  <g>
    <path d="{rrect_path(0, 0, w, h, 0)}" fill="url(#bg{prefix})"/>
    <path d="{circle_path(w * 0.23, h * 0.42, w * 0.46)}" fill="url(#glow{prefix})"/>
    {emblem_group(440, 540, 620, prefix)}
  </g>'''

    face = Face(FONT_NARROW)
    x0 = 920
    cap = 95.0
    size = face.size_for_cap(cap)
    baseline = 540
    text = wordmark(face, x0 - face.left_bearing(HEAD, size), baseline, size, cap, 1.0, GOLD)

    tag_face = Face(FONT_TEXT)
    tag_text = TAGLINE.upper()
    tag_size = 42.0
    tag_track = 14.0 / tag_size
    tag_base = 660
    tag_path = tag_face.path(tag_text, tag_size, 0, 0, tag_track, scale_y=1.0)
    tag_w = tag_face.measure(tag_text, tag_size, tag_track)
    body += f'''  <g>
    {text}
    <g transform="translate({n(x0 - tag_face.left_bearing(tag_text, tag_size))} {n(tag_base)})">
      <path d="{tag_path}" fill="#FFD98A"/>
    </g>
    <path d="{rrect_path(x0, 700, tag_w, 9, 0)}" fill="{GOLD}"/>
  </g>'''
    comment = """<!--
  РУ-ТОРЧИК — splash screen для Android TV.
  Назначение: полноэкранная заставка при холодном старте приложения на ТВ 16:9.
  Размер: 1920×1080. Безопасная зона: 5% (96 px).
  Фон: red-classic. Знак слева, имя и слоган справа.
  Сборка: brand_pack.py; Android: drawable-nodpi/tv_splash.png.
-->"""
    return comment + "\n" + svg_doc(body, w, h, defs)


def raster(svg_text: str, size: int | tuple[int, int]) -> Image.Image:
    w, h = (size, size) if isinstance(size, int) else size
    png = cairosvg.svg2png(bytestring=svg_text.encode("utf-8"), output_width=w, output_height=h)
    return Image.open(io.BytesIO(png)).convert("RGBA")


def asset_purpose(path: Path) -> str:
    """Человеческое описание назначения файла — пишется в метаданные."""
    name = path.name
    parent = path.parent.name
    density = parent.split("-", 1)[1] if "-" in parent else ""

    if name in ("tv_banner.png", "tv_banner.webp"):
        if parent == "drawable-nodpi":
            return "TV-баннер без привязки к плотности; резервный вариант для android:banner."
        return (f"TV-баннер для android:banner, плотность {density}; "
                "показывается в Android TV лончере.")
    if name == "tv_splash.png":
        return ("Полноэкранный splash 1920×1080 для холодного старта Android TV; "
                "подключается через android:windowBackground.")
    if parent.startswith("mipmap-anydpi-v26"):
        return ("Adaptive icon descriptor для Android 8+; ссылается на "
                "mipmap-*/ic_launcher_background и ic_launcher_foreground.")
    if parent.startswith("mipmap-anydpi-v33"):
        return ("Adaptive icon descriptor для Android 13+ с monochrome-слоем "
                "для тематических иконок.")
    if name == "ic_launcher.png":
        return (f"Legacy launcher icon для Android 6–7.1, плотность {density}; "
                "используется как android:icon.")
    if name == "ic_launcher_round.png":
        return (f"Legacy круглая иконка для Android 6–7.1, плотность {density}; "
                "используется как android:roundIcon на поддерживающих лаунчерах.")
    if name == "ic_launcher_background.png":
        return (f"Фоновый слой adaptive icon, плотность {density}; "
                "подключается из mipmap-anydpi-v26/ic_launcher.xml.")
    if name == "ic_launcher_foreground.png":
        return (f"Передний слой adaptive icon, плотность {density}; "
                "знак в safe zone, подключается из mipmap-anydpi-v26.")
    if name == "ic_launcher_monochrome.png":
        return (f"Monochrome-слой для Android 13+, плотность {density}; "
                "используется для themed icons.")
    if name == "app_icon.png":
        return "Универсальная иконка приложения для внутренних экранов и витрин."
    if name == "app_logo.png":
        return "Круглый логотип приложения для внутренних экранов."
    if name == "app_banner.png":
        return "Внутренний баннер 320×180 для экранов приложения и витрин."
    if name == "app_logo_none.png":
        return "Баннер без текста для оверлеев, фонов и локализаций."
    if parent == "values" and name == "colors.xml":
        return "Цвета бренда для Android-приложения; импортируйте в values/colors.xml."
    if parent == "values" and name == "strings.xml":
        return "Строка app_name для манифеста и лончера."
    if name == "AndroidManifest-snippet.xml":
        return ("Фрагмент AndroidManifest.xml: minSdk 23, leanback, banner, "
                "icon, roundIcon, LEANBACK_LAUNCHER.")
    if name == "AndroidTheme-splash.xml":
        return ("Тема полноэкранного splash через android:windowBackground="
                "@drawable/tv_splash.")
    if parent == "android" and name == "README.md":
        return "Инструкция по подключению ресурсов и совместимости Android 6+."
    if name == "brand-sheet.html":
        return "HTML-витрина бренда: знак, палитра, размеры, баннер, feature, splash."
    if name == "splash-tv.svg":
        return "Векторный splash 1920×1080; источник для splash-tv-1920x1080.png."
    if name == "tv-banner.svg":
        return "Векторный TV-баннер 1280×720; источник для drawable-*/tv_banner."
    if name == "tv-banner-notext.svg":
        return "Векторный TV-баннер без текста; для локализаций и оверлеев."
    if name == "feature-graphic.svg":
        return "Векторный feature graphic 1024×500 для Google Play."
    if name == "icon-square.svg":
        return "Векторная квадратная иконка; источник icon-square-1024.png."
    if name == "icon-round.svg":
        return "Векторная круглая иконка; источник icon-round-1024.png."
    if name == "icon-fullbleed.svg":
        return "Векторная full-bleed иконка без полей; источник для store/adaptive."
    if name == "icon-monochrome.svg":
        return "Векторный monochrome-знак; источник для Android 13+ themed icons."
    if name == "adaptive-background.svg":
        return "Векторный фон adaptive icon 108dp; источник ic_launcher_background."
    if name == "adaptive-foreground.svg":
        return "Векторный передний слой adaptive icon 108dp; источник foreground."
    if name == "adaptive-monochrome.svg":
        return "Векторный monochrome-слой adaptive icon; источник для Android 13+."
    if parent == "playstore" and name == "icon-512.png":
        return "Иконка 512×512 для карточки Google Play."
    if parent == "playstore" and name.startswith("feature-graphic"):
        return "Feature graphic 1024×500 для Google Play."
    if parent == "playstore" and name.startswith("tv-banner"):
        return "TV-баннер 1280×720 для Google Play (только PNG/JPEG)."
    if parent == "png" and name.startswith("tv-banner"):
        return "PNG-экспорт TV-баннера для превью и Google Play."
    if parent == "png" and name.startswith("feature-graphic"):
        return "PNG feature graphic 1024×500 для Google Play."
    if parent == "png" and name.startswith("splash-tv"):
        return "PNG splash 1920×1080 для Android TV."
    if parent == "png" and name.startswith("icon-"):
        return "PNG-экспорт иконки для превью, store и документации."
    return "Ресурс бренд-пакета РУ-ТОРЧИК."


def save_png(img: Image.Image, path: Path, purpose: str | None = None) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    info = PngImagePlugin.PngInfo()
    description = purpose or asset_purpose(path)
    info.add_text("Title", path.name)
    info.add_text("Description", description)
    info.add_text("Purpose", description)
    info.add_text("Generator", "ru-torchik-brand/brand_pack.py")
    img.save(path, "PNG", optimize=True, pnginfo=info)


def webp_xmp(name: str, description: str) -> bytes:
    title = html.escape(name, quote=True)
    desc = html.escape(description, quote=True)
    packet = f'''<?xpacket begin="\ufeff" id="W5M0MpCehiHzreSzNTczkc9d"?>
<x:xmpmeta xmlns:x="adobe:ns:meta/">
 <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
  <rdf:Description rdf:about=""
    xmlns:dc="http://purl.org/dc/elements/1.1/"
    xmlns:xmp="http://ns.adobe.com/xap/1.0/">
   <dc:title><rdf:Alt><rdf:li xml:lang="x-default">{title}</rdf:li></rdf:Alt></dc:title>
   <dc:description><rdf:Alt><rdf:li xml:lang="x-default">{desc}</rdf:li></rdf:Alt></dc:description>
   <xmp:CreatorTool>ru-torchik-brand/brand_pack.py</xmp:CreatorTool>
  </rdf:Description>
 </rdf:RDF>
</x:xmpmeta>
<?xpacket end="w"?>'''
    return packet.encode("utf-8")


def save_webp(img: Image.Image, path: Path, quality: int = 95,
              purpose: str | None = None) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    description = purpose or asset_purpose(path)
    img.save(path, "WEBP", quality=quality, method=6,
             xmp=webp_xmp(path.name, description))


def write_svg(path: Path, text: str, purpose: str | None = None) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    if not text.lstrip().startswith("<!--"):
        description = purpose or asset_purpose(path)
        text = (f"<!--\n  {path.name}\n  Назначение: {description}\n"
                f"  Сгенерировано: ru-torchik-brand/brand_pack.py\n-->\n" + text)
    path.write_text(text, encoding="utf-8")


DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}


def build(webp: bool = False, webp_quality: int = 95) -> None:
    for d in (SVG_DIR, PNG_DIR, PLAY_DIR, RES_DIR):
        d.mkdir(parents=True, exist_ok=True)

    svgs = {
        "icon-square": icon_svg("square", "sq"),
        "icon-round": icon_svg("round", "rd"),
        "icon-fullbleed": icon_svg("full", "fb"),
        "icon-monochrome": monochrome_svg("mo"),
        "adaptive-background": adaptive_bg_svg("ab"),
        "adaptive-foreground": adaptive_fg_svg("af"),
        "adaptive-monochrome": adaptive_mono_svg("am"),
        "tv-banner": banner_svg(True, "tv", accent=GOLD, bg_hi=BANNER_BG_HI, bg_mid=BANNER_BG, bg_deep=BANNER_BG_DEEP),
        "tv-banner-notext": banner_svg(False, "tn", accent=GOLD, bg_hi=BANNER_BG_HI, bg_mid=BANNER_BG, bg_deep=BANNER_BG_DEEP),
        "feature-graphic": feature_svg("fg", accent=GOLD_HI),
        "splash-tv": splash_svg("sp"),
    }
    for name, text in svgs.items():
        write_svg(SVG_DIR / f"{name}.svg", text)

    for name in ("icon-square", "icon-round", "icon-fullbleed", "icon-monochrome"):
        save_png(raster(svgs[name], 1024), PNG_DIR / f"{name}-1024.png")
    save_png(raster(svgs["tv-banner"], (1280, 720)), PNG_DIR / "tv-banner-1280x720.png")
    save_png(raster(svgs["tv-banner"], (320, 180)), PNG_DIR / "tv-banner-320x180.png")
    save_png(raster(svgs["feature-graphic"], (1024, 500)), PNG_DIR / "feature-graphic-1024x500.png")
    save_png(raster(svgs["splash-tv"], (1920, 1080)), PNG_DIR / "splash-tv-1920x1080.png")
    save_png(raster(svgs["splash-tv"], (1920, 1080)), RES_DIR / "drawable-nodpi" / "tv_splash.png")

    save_png(raster(svgs["icon-fullbleed"], 512), PLAY_DIR / "icon-512.png")
    save_png(raster(svgs["feature-graphic"], (1024, 500)), PLAY_DIR / "feature-graphic-1024x500.png")
    save_png(raster(svgs["tv-banner"], (1280, 720)), PLAY_DIR / "tv-banner-1280x720.png")

    for dens, scale in DENSITIES.items():
        d = RES_DIR / f"mipmap-{dens}"
        px = int(round(48 * scale))
        save_png(raster(svgs["icon-square"], px), d / "ic_launcher.png")
        save_png(raster(svgs["icon-round"], px), d / "ic_launcher_round.png")
        fpx = int(round(108 * scale))
        save_png(raster(svgs["adaptive-background"], fpx), d / "ic_launcher_background.png")
        save_png(raster(svgs["adaptive-foreground"], fpx), d / "ic_launcher_foreground.png")
        save_png(raster(svgs["adaptive-monochrome"], fpx), d / "ic_launcher_monochrome.png")
        bw, bh = int(round(320 * scale)), int(round(180 * scale))
        drawable_dir = RES_DIR / f"drawable-{dens}"
        for stale in ("tv_banner.png", "tv_banner.webp"):
            (drawable_dir / stale).unlink(missing_ok=True)
        banner_img = raster(svgs["tv-banner"], (bw, bh))
        if webp:
            save_webp(banner_img, drawable_dir / "tv_banner.webp", webp_quality)
        else:
            save_png(banner_img, drawable_dir / "tv_banner.png")

    nodpi_dir = RES_DIR / "drawable-nodpi"
    for stale in ("tv_banner.png", "tv_banner.webp"):
        (nodpi_dir / stale).unlink(missing_ok=True)
    banner_nodpi = raster(svgs["tv-banner"], (320, 180))
    if webp:
        save_webp(banner_nodpi, nodpi_dir / "tv_banner.webp", webp_quality)
    else:
        save_png(banner_nodpi, nodpi_dir / "tv_banner.png")
    save_png(raster(svgs["tv-banner"], (320, 180)), RES_DIR / "mipmap-nodpi" / "app_banner.png")
    save_png(raster(svgs["tv-banner-notext"], (320, 180)), RES_DIR / "mipmap-nodpi" / "app_logo_none.png")
    save_png(raster(svgs["icon-square"], 192), RES_DIR / "mipmap-nodpi" / "app_icon.png")
    save_png(raster(svgs["icon-round"], 192), RES_DIR / "mipmap-nodpi" / "app_logo.png")

    adaptive = ('<?xml version="1.0" encoding="utf-8"?>\n'
                '<!-- Adaptive icon для Android 8+: фон + передний слой. -->\n'
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                '    <background android:drawable="@mipmap/ic_launcher_background" />\n'
                '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
                '</adaptive-icon>\n')
    adaptive33 = ('<?xml version="1.0" encoding="utf-8"?>\n'
                  '<!-- Adaptive icon для Android 13+: фон, передний слой и monochrome. -->\n'
                  '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                  '    <background android:drawable="@mipmap/ic_launcher_background" />\n'
                  '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
                  '    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />\n'
                  '</adaptive-icon>\n')
    for version, xml in (("v26", adaptive), ("v33", adaptive33)):
        d = RES_DIR / f"mipmap-anydpi-{version}"
        d.mkdir(parents=True, exist_ok=True)
        for fname in ("ic_launcher.xml", "ic_launcher_round.xml", "app_icon.xml"):
            (d / fname).write_text(xml, encoding="utf-8")

    (RES_DIR / "values").mkdir(parents=True, exist_ok=True)
    (RES_DIR / "values" / "colors.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Цвета бренда РУ-ТОРЧИК для Android-приложения. -->\n'
        '<resources>\n'
        f'    <color name="brand_bg_deep">{BG_DEEP}</color>\n'
        f'    <color name="brand_bg">{BG}</color>\n'
        f'    <color name="brand_gold">{GOLD}</color>\n'
        f'    <color name="brand_gold_light">{GOLD_HI}</color>\n'
        f'    <color name="brand_cream">{CREAM}</color>\n'
        f'    <color name="brand_red">{RED}</color>\n'
        f'    <color name="ic_launcher_background">{BG}</color>\n'
        '</resources>\n',
        encoding="utf-8",
    )

    build_android_docs(webp)
    build_sheet(svgs)
    build_readme()
    build_asset_guide()
    build_zip()
    print(f"готово: {ROOT}")
    print(f"minSdk: {MIN_SDK}, targetSdk: {TARGET_SDK}")


def build_android_docs(webp: bool = False) -> None:
    android = ROOT / "android"
    android.mkdir(parents=True, exist_ok=True)
    manifest = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Вставьте эти строки в AndroidManifest.xml приложения. -->
<uses-sdk android:minSdkVersion="{MIN_SDK}" android:targetSdkVersion="{TARGET_SDK}" />

<uses-feature android:name="android.software.leanback" android:required="false" />
<uses-feature android:name="android.hardware.touchscreen" android:required="false" />

<application
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:banner="@drawable/tv_banner"
    android:label="@string/app_name">

    <activity android:name=".MainActivity" android:exported="true">
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
            <category android:name="android.intent.category.LEANBACK_LAUNCHER" />
        </intent-filter>
    </activity>
</application>
'''
    (android / "AndroidManifest-snippet.xml").write_text(manifest, encoding="utf-8")

    splash_theme = '''<?xml version="1.0" encoding="utf-8"?>
<!-- Тема для полноэкранной заставки Android TV (API 23+). -->
<resources>
    <style name="Theme.RuTorchik.Splash" parent="@android:style/Theme.Material.NoActionBar">
        <item name="android:windowBackground">@drawable/tv_splash</item>
        <item name="android:windowFullscreen">true</item>
        <item name="android:windowActionModeOverlay">true</item>
    </style>
</resources>
'''
    (android / "AndroidTheme-splash.xml").write_text(splash_theme, encoding="utf-8")

    values = RES_DIR / "values"
    values.mkdir(parents=True, exist_ok=True)
    (values / "strings.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Название приложения для манифеста и TV-лончера. -->\n'
        '<resources>\n'
        '    <string name="app_name">РУ-ТОРЧИК</string>\n'
        '</resources>\n',
        encoding="utf-8",
    )

    readme = f"""# Android 6+ (minSdk {MIN_SDK})

Скопируйте `res/` в `app/src/main/res/`.

## Что работает на какой версии

- Android 6–7.1 (API 23–25): обычные PNG-иконки `mipmap-*/ic_launcher.png` и `ic_launcher_round.png`.
- Android 8+ (API 26+): adaptive icon `mipmap-anydpi-v26/ic_launcher.xml`.
- Android 13+ (API 33+): monochrome-слой `mipmap-anydpi-v33/ic_launcher.xml`.
- Android TV: `drawable-*/tv_banner.png` или `.webp`, обязательный `android:banner` в манифесте.

## Splash screen

`drawable-nodpi/tv_splash.png` — полноэкранная заставка 1920×1080 для холодного старта на Android TV.

Готовая тема: `AndroidTheme-splash.xml`.

```xml
<style name="Theme.RuTorchik.Splash" parent="@android:style/Theme.Material.NoActionBar">
    <item name="android:windowBackground">@drawable/tv_splash</item>
    <item name="android:windowFullscreen">true</item>
</style>
```

На Android 12+ системный splash может перекрывать `windowBackground`; для него используйте цвет фона red-classic и иконку приложения. На Android 6–11 тема работает как обычная полноэкранная заставка.

## Манифест

Смотрите `AndroidManifest-snippet.xml`. Минимум:

Сборка с WebP для TV-баннера:

```bash
python brand_pack.py --webp --webp-quality 95
```

```xml
<uses-sdk android:minSdkVersion="{MIN_SDK}" android:targetSdkVersion="{TARGET_SDK}" />
<uses-feature android:name="android.software.leanback" android:required="false" />
<uses-feature android:name="android.hardware.touchscreen" android:required="false" />

<application
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:banner="@drawable/tv_banner"
    android:label="@string/app_name">
```

`android:roundIcon` появился в API 25, на Android 6 он просто игнорируется.
`android:banner` нужен для появления приложения в TV-лончере.
"""
    (android / "README.md").write_text(readme, encoding="utf-8")


def build_asset_guide() -> None:
    """Таблица «файл → назначение» для всех сгенерированных ресурсов."""
    roots = [
        ROOT / "brand" / "svg",
        ROOT / "brand" / "png",
        ROOT / "playstore",
        ROOT / "android" / "res",
        ROOT / "android",
    ]
    files: list[tuple[Path, str]] = []
    for base in roots:
        if not base.exists():
            continue
        for path in sorted(base.rglob("*")):
            if not path.is_file():
                continue
            if path.name in {"ASSETS.md"}:
                continue
            if path.parent == ROOT / "android" and path.name == "README.md":
                purpose = asset_purpose(path)
            else:
                purpose = asset_purpose(path)
            files.append((path.relative_to(ROOT), purpose))

    lines = [
        "<!--",
        "  РУ-ТОРЧИК — указатель ресурсов.",
        "  Назначение: быстро понять, какой файл за что отвечает.",
        "  Сгенерировано: ru-torchik-brand/brand_pack.py.",
        "-->",
        "# Ресурсы РУ-ТОРЧИК",
        "",
        "Целевая ОС: **Android 6+ (minSdk 23)**.",
        "",
        "| Файл | Назначение |",
        "|---|---|",
    ]
    for rel, purpose in files:
        lines.append(f"| `{rel.as_posix()}` | {purpose} |")
    lines.append("")
    (ROOT / "brand" / "ASSETS.md").write_text("\n".join(lines), encoding="utf-8")


def build_zip() -> None:
    from zipfile import ZIP_DEFLATED, ZipFile

    out = ROOT.parent / "ru-torchik-brand-pack.zip"
    include = ["README.md", "brand_pack.py", "brand", "android", "playstore", "tuner.html", "source"]
    with ZipFile(out, "w", ZIP_DEFLATED) as archive:
        archive.comment = ("РУ-ТОРЧИК — полный бренд-пакет для Android TV. "
                           "minSdk 23, targetSdk 35. "
                           "Сгенерировано brand_pack.py.").encode("utf-8")
        for name in include:
            path = ROOT / name
            if path.is_dir():
                for file in path.rglob("*"):
                    if file.is_file():
                        archive.write(file, Path("ru-torchik-brand") / file.relative_to(ROOT))
            elif path.is_file():
                archive.write(path, Path("ru-torchik-brand") / path.relative_to(ROOT))
    print(f"zip: {out}")


def build_sheet(svgs: dict[str, str]) -> None:
    html = """<!DOCTYPE html>
<!--
  РУ-ТОРЧИК — витрина бренда.
  Назначение: показать знак, палитру, размеры иконок, TV-баннер,
  feature graphic, splash и правила использования.
-->
<html lang="ru">
<head>
<meta charset="utf-8">
<title>РУ-ТОРЧИК — айдентика Android TV</title>
<style>
  :root{--bg:#F5F1E9;--card:#fff;--ink:#211715;--muted:#74665F;--line:#E5DDD2;--gold:#FFD24A;--red:#D4131B;--deep:#120508}
  *{box-sizing:border-box}
  body{margin:0;background:var(--bg);color:var(--ink);font:15px/1.6 -apple-system,BlinkMacSystemFont,"Segoe UI",Arial,sans-serif}
  .wrap{max-width:1080px;margin:0 auto;padding:48px 28px 88px}
  header{display:flex;align-items:center;gap:24px;margin-bottom:18px}
  header img{width:104px;height:104px;border-radius:26px;box-shadow:0 12px 28px rgba(60,24,10,.18)}
  h1{font-size:38px;line-height:1.05;margin:0 0 6px;letter-spacing:-.02em}
  h1 em{font-style:normal;color:#A96A00}
  .sub{color:var(--muted);margin:0}
  h2{font-size:12px;letter-spacing:.16em;text-transform:uppercase;color:var(--muted);margin:48px 0 14px;border-top:1px solid var(--line);padding-top:16px}
  .card{background:var(--card);border:1px solid var(--line);border-radius:0;padding:22px}
  .hero{display:grid;grid-template-columns:1fr 1fr;gap:0;padding:0;overflow:hidden}
  .hero div{display:flex;align-items:center;justify-content:center;padding:28px;min-height:320px}
  .hero .dark{background:radial-gradient(circle at 40% 30%,#9E0C16,#200104 72%)}
  .hero .light{background:#FAF7F1}
  .hero img{width:210px;height:210px;border-radius:0}
  .row{display:flex;gap:24px;flex-wrap:wrap}
  .swatch{display:flex;align-items:center;gap:12px;width:calc(50% - 12px)}
  .chip{width:46px;height:46px;border-radius:0;box-shadow:inset 0 0 0 1px rgba(0,0,0,.08);flex:0 0 auto}
  .swatch b{display:block;font-size:14px}
  .swatch span{font-size:12px;color:var(--muted)}
  .sizes{display:flex;align-items:flex-end;gap:26px;flex-wrap:wrap}
  .sizes figure{margin:0;text-align:center}
  .sizes img{display:block;border-radius:0}
  .sizes figcaption{font-size:12px;color:var(--muted);margin-top:7px}
  .wide{background:#fff;border:1px solid var(--line);border-radius:0;overflow:hidden}
  .wide img{display:block;width:100%;height:auto}
  .rules{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:20px}
  .rules div{border-left:3px solid var(--gold);padding-left:13px}
  .rules b{display:block;font-size:13px}
  .rules span{font-size:13px;color:var(--muted)}
  code{background:#fff;border:1px solid var(--line);border-radius:6px;padding:1px 6px;font-size:12px}
  table{width:100%;border-collapse:collapse;font-size:13px}
  th,td{text-align:left;padding:8px 10px;border-bottom:1px solid var(--line)}
  th{font-size:11px;letter-spacing:.12em;text-transform:uppercase;color:var(--muted)}
  td:last-child,th:last-child{text-align:right;color:var(--muted)}
  @media(max-width:720px){.hero{grid-template-columns:1fr}.hero div{min-height:240px}.swatch{width:100%}}
</style>
</head>
<body>
<div class="wrap">
  <header>
    <img src="png/icon-square-1024.png" alt="">
    <div>
      <h1>РУ-<em>ТОРЧИК</em></h1>
      <p class="sub">Айдентика приложения для Android TV · знак качества · смотри бесплатно</p>
    </div>
  </header>

  <h2>Знак</h2>
  <div class="card hero">
    <div class="light"><img src="png/icon-square-1024.png" alt=""></div>
    <div class="dark"><img src="png/icon-round-1024.png" alt=""></div>
  </div>
  <p class="sub" style="margin-top:12px">Пятиугольный щит из знака качества, внутри — серп и молот. Золотая рамка и красное поле держат узнаваемость, а мягкий радиальный градиент не даёт полю выглядеть плоским.</p>

  <h2>Палитра</h2>
  <div class="card"><div class="row">
    <div class="swatch"><div class="chip" style="background:#200104"></div><div><b>Deep</b><span>#200104</span></div></div>
    <div class="swatch"><div class="chip" style="background:#5A0308"></div><div><b>Red</b><span>#5A0308</span></div></div>
    <div class="swatch"><div class="chip" style="background:#FFD24A"></div><div><b>Gold</b><span>#FFD24A</span></div></div>
    <div class="swatch"><div class="chip" style="background:#D4131B"></div><div><b>Red</b><span>#D4131B</span></div></div>
    <div class="swatch"><div class="chip" style="background:#FFF3D6"></div><div><b>Cream</b><span>#FFF3D6</span></div></div>
  </div></div>

  <h2>Иконки в размерах</h2>
  <div class="card"><div class="sizes">
    <figure><img src="png/icon-square-1024.png" style="width:192px;height:192px"><figcaption>192 px</figcaption></figure>
    <figure><img src="png/icon-square-1024.png" style="width:96px;height:96px"><figcaption>96 px</figcaption></figure>
    <figure><img src="png/icon-square-1024.png" style="width:64px;height:64px"><figcaption>64 px</figcaption></figure>
    <figure><img src="png/icon-square-1024.png" style="width:40px;height:40px"><figcaption>40 px</figcaption></figure>
  </div></div>

  <h2>Плашка Android TV · 320×180</h2>
  <div class="wide" style="max-width:640px"><img src="png/tv-banner-1280x720.png" alt=""></div>

  <h2>Feature graphic · 1024×500</h2>
  <div class="wide"><img src="png/feature-graphic-1024x500.png" alt=""></div>

  <h2>Сплеш-скрин Android TV · 1920×1080</h2>
  <div class="wide"><img src="png/splash-tv-1920x1080.png" alt=""></div>

  <h2>Правила</h2>
  <div class="card"><div class="rules">
    <div><b>Охранное поле</b><span>не меньше 1/4 ширины щита со всех сторон.</span></div>
    <div><b>Минимум</b><span>40 px для иконки, 320×180 для плашки.</span></div>
    <div><b>Фон</b><span>только глубокий красный или чистый светлый.</span></div>
    <div><b>Нельзя</b><span>ломать пропорции щита, убирать серп и молот, менять золото на холодный металл.</span></div>
  </div></div>

  <h2>Что в комплекте</h2>
  <div class="card"><table>
    <tr><th>Файл</th><th>Назначение</th><th>Размер</th></tr>
    <tr><td><code>mipmap-*/ic_launcher.png</code></td><td>иконка</td><td>48–192</td></tr>
    <tr><td><code>mipmap-*/ic_launcher_round.png</code></td><td>круглая</td><td>48–192</td></tr>
    <tr><td><code>mipmap-anydpi-v26/ic_launcher.xml</code></td><td>adaptive icon</td><td>108 dp</td></tr>
    <tr><td><code>drawable-xhdpi/tv_banner.png</code></td><td>TV-плашка</td><td>320×180</td></tr>
    <tr><td><code>drawable-nodpi/tv_splash.png</code></td><td>splash screen</td><td>1920×1080</td></tr>
    <tr><td><code>playstore/icon-512.png</code></td><td>Google Play</td><td>512×512</td></tr>
    <tr><td><code>brand/svg/*.svg</code></td><td>векторные мастеры</td><td>—</td></tr>
  </table></div>
</div>
</body>
</html>
"""
    (ROOT / "brand" / "brand-sheet.html").write_text(html, encoding="utf-8")


def build_readme() -> None:
    readme = """# РУ-ТОРЧИК — айдентика Android TV

Знак: пятиугольный щит знака качества СССР с серпом и молотом.
Палитра: глубокий красный, золото, красное поле, кремовый текст.

## Что внутри

- `android/res/` — иконки, adaptive layers, TV-плашка, цвета;
- `android/AndroidManifest-snippet.xml` — готовый фрагмент манифеста;
- `android/README.md` — что работает на Android 6–7.1, 8+ и 13+;
- `android/AndroidTheme-splash.xml` — тема полноэкранной заставки;
- `brand/svg/` — векторные мастеры;
- `brand/png/` — PNG 1024, 1280×720, 320×180, 1024×500, 1920×1080 splash;
- `brand/brand-sheet.html` — витрина;
- `playstore/` — icon-512, feature graphic, TV banner;
- `android/res/drawable-nodpi/tv_splash.png` — splash screen 1920×1080.

## Пересборка

```bash
python brand_pack.py            # PNG для TV-баннеров
python brand_pack.py --webp     # WebP q95 для TV-баннеров, PNG остаётся в playstore
```

Скрипт заново собирает весь сет, Android-ресурсы, витрину и `../ru-torchik-brand-pack.zip`. Флаг `--webp-quality 90` меняет качество.

## Подключение

Целевая ОС — **Android 6+ (minSdk 23)**. Скопируйте `android/res/` в `app/src/main/res/` и укажите в манифесте:

```xml
<uses-sdk android:minSdkVersion="23" android:targetSdkVersion="35" />
<uses-feature android:name="android.software.leanback" android:required="false" />
<uses-feature android:name="android.hardware.touchscreen" android:required="false" />

<application
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:banner="@drawable/tv_banner"
    android:label="@string/app_name">
```

На Android 6–7.1 используются обычные PNG-иконки; adaptive icon подхватывается с Android 8, monochrome — с Android 13. Для Android TV обязателен `android:banner`, иначе приложение не появится в лончере.
"""
    (ROOT / "README.md").write_text(readme, encoding="utf-8")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Собрать полный сет РУ-ТОРЧИК для Android 6+")
    parser.add_argument("--webp", action="store_true", help="сохранить TV-баннеры в WebP (PNG останется в playstore)")
    parser.add_argument("--webp-quality", type=int, default=95, help="качество WebP, по умолчанию 95")
    args = parser.parse_args()
    build(webp=args.webp, webp_quality=args.webp_quality)
