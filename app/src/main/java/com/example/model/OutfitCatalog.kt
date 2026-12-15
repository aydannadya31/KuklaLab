package com.example.model

enum class OutfitCategory(val titleTr: String) {
    READY_WEAR("Hazır Kıyafet"),
    COSTUME_PALETTE("Kostüm Paleti")
}

/**
 * 52 one-tap safe, fully clothed outfit & costume presets:
 * - 26 Ready-to-Wear Outfits (READY_WEAR)
 * - 26 Themed Costume Palettes (COSTUME_PALETTE)
 * Every entry includes a 3-color visual swatch palette and a face-preserving studio prompt.
 */
enum class OutfitPreset(
    val titleTr: String,
    val subtitleTr: String,
    val category: OutfitCategory,
    val paletteColors: List<Long>,
    val promptDescription: String
) {
    // =========================================================
    // 26 HAZIR KIYAFET (READY-TO-WEAR OUTFITS)
    // =========================================================
    STREETWEAR(
        titleTr = "Sokak Stili",
        subtitleTr = "Hoodie & Kargo",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFFF6B35, 0xFF1F2430, 0xFFF4F6FA),
        promptDescription = "a modern urban streetwear outfit: oversized tangerine-orange and charcoal graphic hoodie, tailored black cargo joggers, and crisp white high-top sneakers"
    ),
    SPORT(
        titleTr = "Spor Kombin",
        subtitleTr = "Atletik Eşofman",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF2DD4BF, 0xFF141B29, 0xFFE2E8F0),
        promptDescription = "a sleek athletic sportswear outfit: fitted zip-up teal and obsidian track jacket, matching athletic running pants with side stripes, and modern running sneakers"
    ),
    FORMAL(
        titleTr = "Şık Takım",
        subtitleTr = "Blazer & Pantolon",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF1E3A5F, 0xFFF8FAFC, 0xFF8B5E3C),
        promptDescription = "a sharp modern tailored suit: structured navy blue blazer over a crisp white crew-neck top, matching slim tailored trousers, and polished brown leather loafers"
    ),
    WINTER(
        titleTr = "Kışlık Stil",
        subtitleTr = "Şişme Mont & Atkı",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFD97706, 0xFF78350F, 0xFF2563EB),
        promptDescription = "a cozy winter fashion outfit: warm caramel puffer jacket, chunky cream knit scarf, dark blue denim jeans, and sturdy winter lace-up boots"
    ),
    DENIM_LEATHER(
        titleTr = "Deri & Kot",
        subtitleTr = "Motorcu Ceketi",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF18181B, 0xFF3B82F6, 0xFFCBD5E1),
        promptDescription = "a classic biker-chic casual outfit: matte black leather moto jacket over a clean white t-shirt, medium-wash straight blue jeans, and black ankle boots"
    ),
    BEIGE_MINIMAL(
        titleTr = "Minimalist Bej",
        subtitleTr = "Sade Şıklık",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFD6C7B2, 0xFFF5EFE6, 0xFF8C7A6B),
        promptDescription = "a refined minimalist monochrome outfit: soft sand-beige knit sweater, tailored warm cream wide-leg trousers, and clean beige minimalist leather sneakers"
    ),
    COLLEGE_VARSITY(
        titleTr = "Kolej Stili",
        subtitleTr = "Varsity Ceket",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF991B1B, 0xFFFEF3C7, 0xFF1E293B),
        promptDescription = "a retro collegiate outfit: burgundy and cream wool-and-leather varsity letterman jacket over a grey tee, dark indigo jeans, and classic low-top sneakers"
    ),
    TRENCH_CLASSIC(
        titleTr = "Trençkot Klasik",
        subtitleTr = "Sonbahar Şıklığı",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFC2A378, 0xFF1C1917, 0xFFE7E5E4),
        promptDescription = "a timeless autumn city outfit: belted camel trench coat worn over a black turtleneck sweater, tailored charcoal pants, and sleek black leather boots"
    ),
    SUMMER_LINEN(
        titleTr = "Yazlık Keten",
        subtitleTr = "Ferah Takım",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFF1F5F9, 0xFF7DD3FC, 0xFFD4A373),
        promptDescription = "a breezy summer resort outfit: relaxed sky-blue buttoned linen shirt with rolled sleeves, crisp white linen trousers, and woven tan espadrille shoes"
    ),
    ROCK_PUNK(
        titleTr = "Rock & Punk",
        subtitleTr = "Ekose & Siyah",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFDC2626, 0xFF111827, 0xFF94A3B8),
        promptDescription = "an edgy concert rock outfit: charcoal graphic band t-shirt layered with a dark denim vest, red-and-black plaid trousers, and chunky black combat boots"
    ),
    SKATER_VIBE(
        titleTr = "Kaykaycı",
        subtitleTr = "Geniş Kesim",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF10B981, 0xFF1E293B, 0xFFFBBF24),
        promptDescription = "a relaxed skater street outfit: emerald green and white striped long-sleeve tee under a dark work overshirt, loose khaki skate pants, and checkerboard canvas sneakers"
    ),
    BOMBER_PILOT(
        titleTr = "Pilot Ceketi",
        subtitleTr = "Haki Bomber",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF4D6B4A, 0xFFFF6B35, 0xFF1F2937),
        promptDescription = "an aviation-inspired casual outfit: olive-green nylon bomber jacket with orange lining detail over a heather-grey shirt, slim black denim, and dark suede boots"
    ),
    PREPPY_ACADEMIC(
        titleTr = "Akademik Stil",
        subtitleTr = "Süveter & Gömlek",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF14532D, 0xFFF8FAFC, 0xFF78716C),
        promptDescription = "a neat dark-academia preppy outfit: forest green cable-knit sweater vest over a crisp white collared shirt, tailored brown houndstooth trousers, and classic oxford shoes"
    ),
    GALA_TUXEDO(
        titleTr = "Gece Şıklığı",
        subtitleTr = "Smokin & Saten",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF0F172A, 0xFFF8FAFC, 0xFFFBBF24),
        promptDescription = "a formal red-carpet evening outfit: tailored black tuxedo jacket with satin lapels, crisp white dress shirt with bow tie, matching black formal trousers, and patent dress shoes"
    ),
    NAUTICAL_SAILOR(
        titleTr = "Denizci Stili",
        subtitleTr = "Lacivert Çizgili",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF1D4ED8, 0xFFFFFFFF, 0xFFEF4444),
        promptDescription = "a crisp coastal nautical outfit: navy-and-white Breton striped long-sleeve top, dark navy tailored chinos with gold button detail, and clean white deck sneakers"
    ),
    SAFARI_UTILITY(
        titleTr = "Safari Kombin",
        subtitleTr = "Çok Cepli Haki",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFB59B6D, 0xFF5C4B32, 0xFFEADBC8),
        promptDescription = "a stylish safari utility outfit: structured khaki belted safari jacket with utility pockets, matching olive-tan cargo pants, and rugged brown leather hiking boots"
    ),
    PASTEL_CARDIGAN(
        titleTr = "Pastel Hırka",
        subtitleTr = "Lavanta & Krem",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFC4B5FD, 0xFFFDE68A, 0xFFF8FAFC),
        promptDescription = "a soft pastel casual outfit: cozy lavender knit button cardigan over a white top, light-wash relaxed denim jeans, and pastel cream sneakers"
    ),
    RETRO_90S(
        titleTr = "Vintage 90'lar",
        subtitleTr = "Renkli Rüzgarlık",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF7C3AED, 0xFF06B6D4, 0xFFF43F5E),
        promptDescription = "a vibrant 1990s retro streetwear outfit: purple, turquoise, and magenta color-block windbreaker jacket, classic light-blue straight jeans, and chunky 90s white trainers"
    ),
    BOHO_CHIC(
        titleTr = "Bohem Stil",
        subtitleTr = "Desenli Tunik",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFD97757, 0xFFF3E5D8, 0xFF3F6212),
        promptDescription = "a modest bohemian fashion outfit: terracotta embroidered long-sleeve blouse, flowing earthy olive-patterned maxi skirt or wide trousers, and tan suede boots"
    ),
    OVERSIZE_SWEAT(
        titleTr = "Eşofman Takım",
        subtitleTr = "Rahat Günlük",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF64748B, 0xFFCBD5E1, 0xFF0F172A),
        promptDescription = "a clean modern athleisure loungewear set: matching slate-grey heavyweight crewneck sweatshirt and tapered fleece sweatpants with crisp white athletic sneakers"
    ),
    RAIN_CITY(
        titleTr = "Yağmurluk",
        subtitleTr = "Sarı Parka",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFEAB308, 0xFF1E293B, 0xFF38BDF8),
        promptDescription = "a bright rainy-day city outfit: waterproof mustard-yellow hooded rain parka (hood down so hair and face stay visible), dark waterproof pants, and matte navy rain boots"
    ),
    DENIM_ON_DENIM(
        titleTr = "Çift Kot",
        subtitleTr = "İndigo Takım",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF1E40AF, 0xFF60A5FA, 0xFFF8FAFC),
        promptDescription = "a trendy double-denim outfit: structured medium-blue denim trucker jacket over a crisp white tee, matching dark indigo straight jeans, and tan leather boots"
    ),
    EXECUTIVE_CHIC(
        titleTr = "Ofis Şıklığı",
        subtitleTr = "Bordo Blazer",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF881337, 0xFFFCE7F3, 0xFF1F2937),
        promptDescription = "a polished modern business outfit: tailored burgundy wine blazer over a cream silk blouse, slim charcoal dress trousers, and sleek black closed-toe loafers"
    ),
    RETRO_DISCO(
        titleTr = "Sahne Işığı",
        subtitleTr = "Parıltılı Ceket",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFFBBF24, 0xFF18181B, 0xFFF472B6),
        promptDescription = "a glamorous stage performance outfit: shimmering metallic gold-and-black sequined bomber jacket, fitted dark high-waisted pants, and stylish metallic stage boots"
    ),
    TENNIS_CLUB(
        titleTr = "Tenis Kulübü",
        subtitleTr = "Beyaz & Yeşil",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFFF8FAFC, 0xFF16A34A, 0xFF1E3A8A),
        promptDescription = "a crisp country-club athletic outfit: classic white collared polo shirt with green trim, tailored navy athletic pants, and clean white court sneakers"
    ),
    URBAN_TECH(
        titleTr = "Şehir Utility",
        subtitleTr = "Anorak & Kargo",
        category = OutfitCategory.READY_WEAR,
        paletteColors = listOf(0xFF334155, 0xFF22D3EE, 0xFF0F172A),
        promptDescription = "a sleek modern urban utility outfit: matte charcoal half-zip technical anorak jacket with cyan zippers, articulated black utility pants, and modern trail sneakers"
    ),

    // =========================================================
    // 26 KOSTÜM PALETİ (THEMED COSTUME PALETTES)
    // =========================================================
    SPACE_SUIT(
        titleTr = "Uzay Giysisi",
        subtitleTr = "Astronot Kostümü",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFF8FAFC, 0xFFFF6B35, 0xFF334155),
        promptDescription = "a futuristic white, graphite, and bright tangerine astronaut flight suit with mission patches, utility belt, and sturdy space boots (no helmet so the full face and hair remain completely visible)"
    ),
    CYBER_NEON(
        titleTr = "Siber Neon",
        subtitleTr = "Techwear Zırh",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF0F172A, 0xFF06B6D4, 0xFFD946EF),
        promptDescription = "a futuristic cyberpunk techwear costume: matte-black armored jacket with glowing cyan and magenta neon light strips, futuristic tactical pants, and glowing urban combat boots"
    ),
    SUPERHERO(
        titleTr = "Süper Kahraman",
        subtitleTr = "Kızıl & Altın",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFDC2626, 0xFF1D4ED8, 0xFFFBBF24),
        promptDescription = "a vibrant, modest full-body superhero costume in crimson red, royal blue, and gold emblem accents with armored gauntlets and heroic boots (no mask so face and hair remain completely visible)"
    ),
    MEDIEVAL_KNIGHT(
        titleTr = "Şövalye Zırhı",
        subtitleTr = "Çelik & Bordo",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF94A3B8, 0xFF991B1B, 0xFFFBBF24),
        promptDescription = "a detailed medieval fantasy knight armor costume: polished silver steel breastplate and pauldrons over a crimson tabard, chainmail sleeves, armored greaves, and steel boots (no helmet so full face and hair are visible)"
    ),
    PIRATE_CAPTAIN(
        titleTr = "Korsan Kaptanı",
        subtitleTr = "Okyanus Paleti",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF7F1D1D, 0xFF1C1917, 0xFFF59E0B),
        promptDescription = "a swashbuckling pirate captain costume: ornate deep-crimson coat with gold buttons over a white ruffled shirt, wide brown leather belt, dark breeches, and tall pirate boots (no hat covering hair/face)"
    ),
    NINJA_SHADOW(
        titleTr = "Gölge Ninja",
        subtitleTr = "Gece Savaşçısı",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF111827, 0xFF4F46E5, 0xFFE11D48),
        promptDescription = "a sleek martial-arts ninja costume: midnight-black and indigo shinobi tunic with crimson sash wrap, arm bracers, shin wraps, and flexible tabi boots (no face mask so exact face and hair remain fully visible)"
    ),
    SAMURAI_GOLD(
        titleTr = "Samuray Zırhı",
        subtitleTr = "Altın & Lacivert",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF1E3A8A, 0xFFF59E0B, 0xFFDC2626),
        promptDescription = "a noble traditional samurai armor costume: lacquered dark-blue and gold layered plates over a kimono tunic, crimson silk cord ties, armored shin guards, and sandals (no helmet so face and hair stay visible)"
    ),
    WIZARD_ARCANE(
        titleTr = "Büyücü Cübbesi",
        subtitleTr = "Yıldızlı Mor",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF5B21B6, 0xFFFBBF24, 0xFF38BDF8),
        promptDescription = "a magical fantasy wizard costume: deep royal-purple robe decorated with subtle gold celestial star embroidery, wide ornate sash belt, fitted dark trousers, and buckled fantasy boots (no hat)"
    ),
    STEAMPUNK_INVENTOR(
        titleTr = "Steampunk",
        subtitleTr = "Bakır & Deri",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF78350F, 0xFFD97706, 0xFF14B8A6),
        promptDescription = "a Victorian steampunk inventor costume: tailored chocolate-brown waistcoat with brass gear buttons, crisp cream shirt with leather wrist straps, striped trousers, and tall laced Victorian boots"
    ),
    COWBOY_WESTERN(
        titleTr = "Vahşi Batı",
        subtitleTr = "Kovboy Paleti",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF92400E, 0xFFDC2626, 0xFF1E40AF),
        promptDescription = "a classic Western cowboy costume: suede tan fringed vest over a red-and-white checkered shirt, red bandana scarf around neck, dark denim jeans with silver buckle belt, and Western leather boots (no hat)"
    ),
    ROYAL_MONARCH(
        titleTr = "Kraliyet",
        subtitleTr = "Kadife & Altın",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF1D4ED8, 0xFFFBBF24, 0xFFF8FAFC),
        promptDescription = "a regal royal monarch costume: embroidered royal-blue velvet tunic with gold brocade trim, ceremonial sash, white trim collar, tailored white-and-gold trousers, and polished royal boots"
    ),
    MECHA_PILOT(
        titleTr = "Meka Pilotu",
        subtitleTr = "Bilim Kurgu",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF0EA5E9, 0xFFF8FAFC, 0xFFFF6B35),
        promptDescription = "an anime-inspired sci-fi mecha pilot flight suit: sleek form-fitting white, sky-blue, and tangerine paneled armored plugsuit with geometric seams and cybernetic boots (no helmet)"
    ),
    SECRET_AGENT(
        titleTr = "Gizli Ajan",
        subtitleTr = "Taktik Siyah",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF09090B, 0xFF52525B, 0xFF10B981),
        promptDescription = "a high-tech spy secret agent costume: sleek matte-black tactical stealth suit with subtle charcoal armor padding, utility belt with glowing emerald buckle, and black combat boots"
    ),
    F1_RACER(
        titleTr = "F1 Yarışçısı",
        subtitleTr = "Kırmızı Tulum",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFEF4444, 0xFFFFFFFF, 0xFF111827),
        promptDescription = "a professional motorsport Formula racing driver jumpsuit in vivid scarlet red with white and black racing stripes, sponsor-style geometric patches, and racing shoes (no helmet)"
    ),
    MASTER_CHEF(
        titleTr = "Usta Şef",
        subtitleTr = "Mutfak Kostümü",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFFFFFFF, 0xFF1E293B, 0xFFEF4444),
        promptDescription = "a crisp gourmet master chef costume: double-breasted white chef jacket with red neckerchief, neat waist apron, classic black-and-white houndstooth chef pants, and black kitchen clogs (no chef hat covering hair)"
    ),
    FIREFIGHTER_HERO(
        titleTr = "İtfaiyeci",
        subtitleTr = "Reflektörlü",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFB91C1C, 0xFFFACC15, 0xFF1F2937),
        promptDescription = "a heroic firefighter uniform costume: heavy crimson-and-navy turnout jacket with bright yellow reflective safety stripes, matching reflective turnout trousers, and sturdy black rescue boots (no helmet)"
    ),
    DOCTOR_LAB(
        titleTr = "Doktor & Bilim",
        subtitleTr = "Beyaz Önlük",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFFFFFFF, 0xFF0D9488, 0xFF38BDF8),
        promptDescription = "a clean medical doctor costume: crisp white knee-length lab coat with a stethoscope around the neck worn over teal hospital scrubs and comfortable white clinical sneakers"
    ),
    EGYPT_PHARAOH(
        titleTr = "Antik Mısır",
        subtitleTr = "Altın & Turkuaz",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFF59E0B, 0xFF06B6D4, 0xFFF8FAFC),
        promptDescription = "a regal ancient Egyptian costume: pleated white linen tunic with an ornate wide gold-and-turquoise beaded collar, gold arm cuffs, decorated gold belt sash, full-length linen trousers, and golden sandals"
    ),
    VIKING_WARRIOR(
        titleTr = "Viking",
        subtitleTr = "Kuzey Kürkü",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF78350F, 0xFF475569, 0xFFD6D3D1),
        promptDescription = "a rugged Nordic Viking explorer costume: layered brown leather tunic with faux-fur shoulder mantle, iron belt buckle, wrapped dark wool trousers, and laced Nordic fur-trimmed boots (no helmet)"
    ),
    FOREST_ELF(
        titleTr = "Orman Elfi",
        subtitleTr = "Zümrüt & Altın",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF047857, 0xFF84CC16, 0xFF92400E),
        promptDescription = "an enchanting fantasy forest ranger costume: emerald-green leaf-stitched tunic with gold leaf filigree, brown leather belt and bracers, fitted dark moss leggings, and laced woodland boots"
    ),
    HIPHOP_STAR(
        titleTr = "Hip-Hop Yıldızı",
        subtitleTr = "Altın Zincir",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFF59E0B, 0xFF9333EA, 0xFF111827),
        promptDescription = "a bold stage hip-hop star costume: purple velvet track jacket with gold stripe accents, stylish gold chain necklace, baggy black parachute pants, and gold-accented high-top sneakers"
    ),
    DISCO_80S(
        titleTr = "80'ler Neon",
        subtitleTr = "Retro Disko",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFEC4899, 0xFF22D3EE, 0xFFFACC15),
        promptDescription = "an energetic 1980s retro neon dance costume: electric pink-and-cyan geometric patterned jacket, bright yellow belt, fitted dark metallic pants, and retro high-top sneakers"
    ),
    ARCTIC_EXPLORER(
        titleTr = "Kutup Kaşifi",
        subtitleTr = "Buzul Paleti",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF0284C7, 0xFFE0F2FE, 0xFFF97316),
        promptDescription = "an expedition arctic explorer costume: insulated glacier-blue and safety-orange expedition parka with faux-fur collar (hood down), thermal snow trousers, and heavy snow boots"
    ),
    GLADIATOR_ARENA(
        titleTr = "Gladyatör",
        subtitleTr = "Bronz & Kızıl",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFB45309, 0xFF991B1B, 0xFF292524),
        promptDescription = "a heroic Roman arena gladiator costume: bronze-accented leather chest armor over a modest crimson tunic, leather arm guards, protective dark leggings, and laced Roman leather boots"
    ),
    SCIENTIST_PRO(
        titleTr = "Çılgın Mucit",
        subtitleTr = "Laboratuvar",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFF84CC16, 0xFFF8FAFC, 0xFF6366F1),
        promptDescription = "a fun futuristic scientist inventor costume: crisp white asymmetrical lab coat with glowing lime-green pocket badges over an indigo sweater, dark fitted pants, and sleek tech sneakers"
    ),
    CIRCUS_RINGMASTER(
        titleTr = "Sirk Şefi",
        subtitleTr = "Kırmızı Frak",
        category = OutfitCategory.COSTUME_PALETTE,
        paletteColors = listOf(0xFFDC2626, 0xFFFBBF24, 0xFF18181B),
        promptDescription = "a vibrant circus ringmaster show costume: red tailcoat jacket with gold epaulets and braided trim, white waistcoat with black bow tie, tailored black trousers, and tall polished black boots (no hat)"
    );

    companion object {
        val readyWearList: List<OutfitPreset> = entries.filter { it.category == OutfitCategory.READY_WEAR }
        val costumePaletteList: List<OutfitPreset> = entries.filter { it.category == OutfitCategory.COSTUME_PALETTE }
    }
}

/**
 * Curated color-palette suggestion filters for quickly narrowing down the 52 outfits & costumes.
 */
enum class ColorPaletteFilter(
    val titleTr: String,
    val previewColors: List<Long>
) {
    ALL("Tümü", listOf(0xFFFF6B35, 0xFF2DD4BF, 0xFFFBBF24)),
    WARM_FIRE("Sıcak & Ateş", listOf(0xFFFF6B35, 0xFFDC2626, 0xFFFBBF24)),
    NEON_CYBER("Neon & Siber", listOf(0xFF06B6D4, 0xFFD946EF, 0xFFEC4899)),
    COOL_OCEAN("Soğuk & Deniz", listOf(0xFF1D4ED8, 0xFF2DD4BF, 0xFF0EA5E9)),
    DARK_NOBLE("Koyu & Asil", listOf(0xFF0F172A, 0xFF334155, 0xFF64748B)),
    EARTH_NATURE("Doğal & Toprak", listOf(0xFFB59B6D, 0xFF4D6B4A, 0xFF78350F)),
    LIGHT_PASTEL("Açık & Pastel", listOf(0xFFF8FAFC, 0xFFC4B5FD, 0xFF7DD3FC)),
    ROYAL_GOLD("Altın & Kraliyet", listOf(0xFFF59E0B, 0xFF881337, 0xFF5B21B6));

    fun matches(preset: OutfitPreset): Boolean {
        if (this == ALL) return true
        return preset.paletteColors.any { argb -> colorMatchesFamily(argb, this) }
    }

    companion object {
        private fun colorMatchesFamily(argb: Long, filter: ColorPaletteFilter): Boolean {
            val r = ((argb shr 16) and 0xFF) / 255f
            val g = ((argb shr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            val delta = maxC - minC
            val lum = (maxC + minC) * 0.5f
            val sat = if (delta < 0.001f) 0f else delta / (1f - kotlin.math.abs(2f * lum - 1f)).coerceAtLeast(0.001f)
            val hue = when {
                delta < 0.001f -> 0f
                maxC == r -> 60f * (((g - b) / delta) % 6f)
                maxC == g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }.let { if (it < 0f) it + 360f else it }

            return when (filter) {
                ALL -> true
                WARM_FIRE -> sat > 0.45f && lum in 0.25f..0.68f && (hue <= 52f || hue >= 342f)
                NEON_CYBER -> sat > 0.62f && lum in 0.42f..0.72f && (hue in 175f..205f || hue in 278f..340f)
                COOL_OCEAN -> sat > 0.35f && lum in 0.22f..0.70f && hue in 162f..240f
                DARK_NOBLE -> lum < 0.20f || (sat < 0.24f && lum < 0.42f)
                EARTH_NATURE -> (hue in 24f..155f && sat in 0.16f..0.68f && lum in 0.18f..0.68f)
                LIGHT_PASTEL -> lum >= 0.78f || (lum >= 0.68f && sat <= 0.60f)
                ROYAL_GOLD -> (sat > 0.50f && hue in 36f..54f && lum in 0.42f..0.62f) ||
                    (sat > 0.42f && lum in 0.20f..0.52f && (hue in 252f..345f))
            }
        }
    }
}

/**
 * Curated 1-tap style-matching combinations pairing an outfit, matching joint accessories,
 * and a complementary stage theme (plus optional signature animation style).
 */
data class StyleMatchCombo(
    val id: String,
    val titleTr: String,
    val subtitleTr: String,
    val outfit: OutfitPreset,
    val accessories: Set<AccessoryType>,
    val stageTheme: StageTheme,
    val suggestedStyle: AnimationStyle? = null
) {
    companion object {
        val curatedCombos: List<StyleMatchCombo> = listOf(
            StyleMatchCombo(
                id = "cyber_stage",
                titleTr = "Siber Sahne",
                subtitleTr = "Neon Zırh + Gözlük + Kanat",
                outfit = OutfitPreset.CYBER_NEON,
                accessories = setOf(AccessoryType.SUNGLASSES, AccessoryType.WINGS),
                stageTheme = StageTheme.NEON_GRID,
                suggestedStyle = AnimationStyle.ROBOT_POP
            ),
            StyleMatchCombo(
                id = "royal_gala",
                titleTr = "Kraliyet Galası",
                subtitleTr = "Kadife + Taç + Pelerin",
                outfit = OutfitPreset.ROYAL_MONARCH,
                accessories = setOf(AccessoryType.CROWN, AccessoryType.CAPE),
                stageTheme = StageTheme.SUNSET_STAGE,
                suggestedStyle = AnimationStyle.WAVE_HELLO
            ),
            StyleMatchCombo(
                id = "hero_action",
                titleTr = "Süper Kahraman",
                subtitleTr = "Kızıl Kostüm + Pelerin",
                outfit = OutfitPreset.SUPERHERO,
                accessories = setOf(AccessoryType.CAPE),
                stageTheme = StageTheme.STUDIO_DARK,
                suggestedStyle = AnimationStyle.MARTIAL_KICK
            ),
            StyleMatchCombo(
                id = "street_star",
                titleTr = "Sokak Yıldızı",
                subtitleTr = "Hoodie + Gözlük + Neon",
                outfit = OutfitPreset.STREETWEAR,
                accessories = setOf(AccessoryType.SUNGLASSES),
                stageTheme = StageTheme.NEON_GRID,
                suggestedStyle = AnimationStyle.DANCE_GROOVE
            ),
            StyleMatchCombo(
                id = "space_voyager",
                titleTr = "Uzay Yolcusu",
                subtitleTr = "Astronot + Neon Kanat",
                outfit = OutfitPreset.SPACE_SUIT,
                accessories = setOf(AccessoryType.WINGS),
                stageTheme = StageTheme.SPACE_VOID,
                suggestedStyle = AnimationStyle.ZERO_GRAVITY
            ),
            StyleMatchCombo(
                id = "disco_80s_fever",
                titleTr = "80'ler Disko",
                subtitleTr = "Neon Ceket + Gözlük",
                outfit = OutfitPreset.DISCO_80S,
                accessories = setOf(AccessoryType.SUNGLASSES),
                stageTheme = StageTheme.SUNSET_STAGE,
                suggestedStyle = AnimationStyle.DANCE_GROOVE
            ),
            StyleMatchCombo(
                id = "pirate_legend",
                titleTr = "Korsan Efsanesi",
                subtitleTr = "Kaptan Ceketi + Pelerin",
                outfit = OutfitPreset.PIRATE_CAPTAIN,
                accessories = setOf(AccessoryType.CAPE),
                stageTheme = StageTheme.SUNSET_STAGE,
                suggestedStyle = AnimationStyle.IDLE_STAND
            ),
            StyleMatchCombo(
                id = "gala_vip",
                titleTr = "Gece VIP",
                subtitleTr = "Smokin + Taç + Gözlük",
                outfit = OutfitPreset.GALA_TUXEDO,
                accessories = setOf(AccessoryType.CROWN, AccessoryType.SUNGLASSES),
                stageTheme = StageTheme.STUDIO_DARK,
                suggestedStyle = AnimationStyle.WAVE_HELLO
            )
        )
    }
}

