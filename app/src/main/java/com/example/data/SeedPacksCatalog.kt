package com.example.data

import com.example.audio.MemeSoundEffect

object SeedPacksCatalog {

    // Photorealistic Real Meme Reaction Drawables
    const val DRAWABLE_SHOCKED_BRO = "meme_shocked_bro_1795778955452"
    const val DRAWABLE_SMUG_SIGMA = "meme_smug_sigma_1795778957265"
    const val DRAWABLE_LAUGHING_ROAST = "meme_laughing_roast_1795778959721"
    const val DRAWABLE_SAD_MOYE = "meme_sad_moye_1795778958472"
    const val DRAWABLE_CHAI_UNCLE = "meme_chai_uncle_1795778960553"
    const val DRAWABLE_CRICKET_HYPE = "meme_cricket_hype_1795778964339"
    const val DRAWABLE_BIRYANI_BOSS = "meme_biryani_boss_1795778997048"
    const val DRAWABLE_PAISA_BARBAAD = "meme_paisa_barbaad_1795779026934"

    // Illustrated Artwork Drawables
    const val DRAWABLE_STREET_HYPE = "img_pack_street_hype_1795769905113"
    const val DRAWABLE_CHAI_VIBES = "img_pack_chai_vibes_1795769906084"
    const val DRAWABLE_SIGMA_ROAST = "img_pack_sigma_roast_1795769907118"
    const val DRAWABLE_HERO_BANNER = "img_hero_banner_1795769905108"

    fun buildSeedPacks(): List<Pair<StickerPackEntity, List<StickerEntity>>> {
        val now = System.currentTimeMillis()

        // PACK 0 (FEATURED): Real Photo Desi Memes with Real Meme Sound Effects + Animation
        val realPackId = "pack_real_desi_memes"
        val realPack = StickerPackEntity(
            id = realPackId,
            name = "Real Desi Memes (SFX)",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Real Memes",
            description = "Real photorealistic Desi meme reactions with real WAV meme sound effects (Vine Boom, Sad Violin, Airhorn, Sigma Phonk) & live animation!",
            isAnimated = true,
            isVoiced = true,
            isTrending = true,
            trendSource = "Real Viral Memes",
            trendHeatScore = 100,
            isDownloadedOffline = false,
            coverDrawableName = DRAWABLE_SHOCKED_BRO,
            createdAt = now + 1000
        )
        val realPackStickers = listOf(
            StickerEntity(
                id = "${realPackId}_1",
                packId = realPackId,
                fileName = "real_meme_1.webp",
                captionTop = "YE KYA DEKH LIYA?!",
                captionBottom = "SCENE OFF BRO 😱",
                voiceText = "Arre bhai yeh kya dekh liya! Full shock!",
                soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                emojis = "😱,📱,💥",
                animationStyle = StickerAnimationStyle.GLITCH_SHAKE.name,
                accentColorHex = "#FF3B8D",
                bgDrawableName = DRAWABLE_SHOCKED_BRO,
                orderIndex = 0
            ),
            StickerEntity(
                id = "${realPackId}_2",
                packId = realPackId,
                fileName = "real_meme_2.webp",
                captionTop = "MOYE MOYE 😭",
                captionBottom = "DIL TOOT GAYA",
                voiceText = "Moye moye! Bhai mera toh moye moye ho gaya!",
                soundEffectKey = MemeSoundEffect.SAD_VIOLIN_MOYE.key,
                emojis = "😭,🎻,🌧️",
                animationStyle = StickerAnimationStyle.WOBBLE.name,
                accentColorHex = "#00E5FF",
                bgDrawableName = DRAWABLE_SAD_MOYE,
                orderIndex = 1
            ),
            StickerEntity(
                id = "${realPackId}_3",
                packId = realPackId,
                fileName = "real_meme_3.webp",
                captionTop = "GAJAB BEIZZATTI 💀",
                captionBottom = "HAS HAS KE PAGAL",
                voiceText = "Gajab beizzatti hai yaar! Ha ha ha!",
                soundEffectKey = MemeSoundEffect.COMEDY_DRUM.key,
                emojis = "😂,💀,👉",
                animationStyle = StickerAnimationStyle.BOUNCE.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_LAUGHING_ROAST,
                orderIndex = 2
            ),
            StickerEntity(
                id = "${realPackId}_4",
                packId = realPackId,
                fileName = "real_meme_4.webp",
                captionTop = "SIGMA RULE #1",
                captionBottom = "APUN KO FARAK NAHI",
                voiceText = "Sigma rule number one! Apun ko farak nahi padta!",
                soundEffectKey = MemeSoundEffect.SIGMA_PHONK.key,
                emojis = "🕶️,🗿,👑",
                animationStyle = StickerAnimationStyle.NEON_GLOW.name,
                accentColorHex = "#FFB300",
                bgDrawableName = DRAWABLE_SMUG_SIGMA,
                orderIndex = 3
            ),
            StickerEntity(
                id = "${realPackId}_5",
                packId = realPackId,
                fileName = "real_meme_5.webp",
                captionTop = "PAISA BARBAAD 💸",
                captionBottom = "KHALI BATUA BRO",
                voiceText = "Paisa barbaad! Ekdum khali batua!",
                soundEffectKey = MemeSoundEffect.BRUH_DROP.key,
                emojis = "💸,😭,📉",
                animationStyle = StickerAnimationStyle.SPIN_POP.name,
                accentColorHex = "#EF4444",
                bgDrawableName = DRAWABLE_PAISA_BARBAAD,
                orderIndex = 4
            ),
            StickerEntity(
                id = "${realPackId}_6",
                packId = realPackId,
                fileName = "real_meme_6.webp",
                captionTop = "CHAKKA! BOOM BOOM",
                captionBottom = "JEET GAYE BHAI 🏏",
                voiceText = "Chakka! Seedha stadium ke bahar! Jeet gaye bhai!",
                soundEffectKey = MemeSoundEffect.CRICKET_ROAR.key,
                emojis = "🏏,🎆,🏆",
                animationStyle = StickerAnimationStyle.PULSE.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_CRICKET_HYPE,
                orderIndex = 5
            )
        )

        val pack1Id = "pack_kya_bolti_public"
        val pack1 = StickerPackEntity(
            id = pack1Id,
            name = "Kya Bolti Public",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Desi Memes",
            description = "Iconic Mumbai-Karachi street hype voiced Vinglish stickers with real DJ Airhorn & Vine Boom audio.",
            isAnimated = true,
            isVoiced = true,
            isTrending = true,
            trendSource = "Reels & Shorts",
            trendHeatScore = 99,
            isDownloadedOffline = false,
            coverDrawableName = DRAWABLE_STREET_HYPE,
            createdAt = now
        )
        val pack1Stickers = listOf(
            StickerEntity(
                id = "${pack1Id}_1",
                packId = pack1Id,
                fileName = "kya_bolti_1.webp",
                captionTop = "KYA BOLTI PUBLIC!",
                captionBottom = "FULL POWER BRO 🔥",
                voiceText = "Kya bolti public! Full power bro!",
                soundEffectKey = MemeSoundEffect.AIRHORN_HYPE.key,
                emojis = "🔥,😎,🎤",
                animationStyle = StickerAnimationStyle.BOUNCE.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_STREET_HYPE,
                orderIndex = 0
            ),
            StickerEntity(
                id = "${pack1Id}_2",
                packId = pack1Id,
                fileName = "kya_bolti_2.webp",
                captionTop = "SCENE KYA HAI?",
                captionBottom = "AJA BAHAR BHAI",
                voiceText = "Oye scene kya hai? Aaja bahar bhai!",
                soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                emojis = "👀,🔥",
                animationStyle = StickerAnimationStyle.WOBBLE.name,
                accentColorHex = "#FFB300",
                bgDrawableName = DRAWABLE_SMUG_SIGMA,
                orderIndex = 1
            ),
            StickerEntity(
                id = "${pack1Id}_3",
                packId = pack1Id,
                fileName = "kya_bolti_3.webp",
                captionTop = "KHATAM TATA",
                captionBottom = "BYE BYE GAYA 👋",
                voiceText = "Khatam! Tata! Bye bye! Gaya!",
                soundEffectKey = MemeSoundEffect.COMEDY_DRUM.key,
                emojis = "👋,😂",
                animationStyle = StickerAnimationStyle.SPIN_POP.name,
                accentColorHex = "#FF3B8D",
                bgDrawableName = DRAWABLE_LAUGHING_ROAST,
                orderIndex = 2
            ),
            StickerEntity(
                id = "${pack1Id}_4",
                packId = pack1Id,
                fileName = "kya_bolti_4.webp",
                captionTop = "MACHAYENGE!",
                captionBottom = "SYSTEM HANG ⚡",
                voiceText = "Aaj toh machayenge, system hang kar denge!",
                soundEffectKey = MemeSoundEffect.AIRHORN_HYPE.key,
                emojis = "⚡,🎉",
                animationStyle = StickerAnimationStyle.GLITCH_SHAKE.name,
                accentColorHex = "#00E5FF",
                bgDrawableName = DRAWABLE_CRICKET_HYPE,
                orderIndex = 3
            ),
            StickerEntity(
                id = "${pack1Id}_5",
                packId = pack1Id,
                fileName = "kya_bolti_5.webp",
                captionTop = "PAISA HO TOH",
                captionBottom = "KYA KUCH NAHI 💸",
                voiceText = "Bhai paisa ho toh kya kuch nahi ho sakta!",
                soundEffectKey = MemeSoundEffect.BRUH_DROP.key,
                emojis = "💸,🤑",
                animationStyle = StickerAnimationStyle.PULSE.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_PAISA_BARBAAD,
                orderIndex = 4
            ),
            StickerEntity(
                id = "${pack1Id}_6",
                packId = pack1Id,
                fileName = "kya_bolti_6.webp",
                captionTop = "WAH BHAI WAH",
                captionBottom = "OP BOLTE 🏆",
                voiceText = "Wah bhai wah! Ekdum OP bolte!",
                soundEffectKey = MemeSoundEffect.CRICKET_ROAR.key,
                emojis = "🏆,👏",
                animationStyle = StickerAnimationStyle.BOUNCE.name,
                accentColorHex = "#FFB300",
                bgDrawableName = DRAWABLE_CHAI_UNCLE,
                orderIndex = 5
            )
        )

        val pack2Id = "pack_scene_kya_hai"
        val pack2 = StickerPackEntity(
            id = pack2Id,
            name = "Chai & Biryani Vibes",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Desi Memes",
            description = "Real Desi photo memes — cutting chai, biryani love, Lahore-Karachi-Delhi daily classics with real audio.",
            isAnimated = true,
            isVoiced = true,
            isTrending = true,
            trendSource = "Desi Viral",
            trendHeatScore = 97,
            isDownloadedOffline = false,
            coverDrawableName = DRAWABLE_CHAI_UNCLE,
            createdAt = now - 1000
        )
        val pack2Stickers = listOf(
            StickerEntity(
                id = "${pack2Id}_1",
                packId = pack2Id,
                fileName = "chai_1.webp",
                captionTop = "CHAI PILO FRAANDS",
                captionBottom = "GARAM HAI ☕",
                voiceText = "Hello fraands! Chai pilo, garam garam chai!",
                soundEffectKey = MemeSoundEffect.CHAI_CHIME.key,
                emojis = "☕,😎",
                animationStyle = StickerAnimationStyle.WOBBLE.name,
                accentColorHex = "#FFB300",
                bgDrawableName = DRAWABLE_CHAI_UNCLE,
                orderIndex = 0
            ),
            StickerEntity(
                id = "${pack2Id}_2",
                packId = pack2Id,
                fileName = "chai_2.webp",
                captionTop = "BIRYANI IS LOVE",
                captionBottom = "NO ARGUMENT 🍛",
                voiceText = "Biryani pe koi compromise nahi bhai!",
                soundEffectKey = MemeSoundEffect.AIRHORN_HYPE.key,
                emojis = "🍛,❤️",
                animationStyle = StickerAnimationStyle.BOUNCE.name,
                accentColorHex = "#FF6B00",
                bgDrawableName = DRAWABLE_BIRYANI_BOSS,
                orderIndex = 1
            ),
            StickerEntity(
                id = "${pack2Id}_3",
                packId = pack2Id,
                fileName = "chai_3.webp",
                captionTop = "ACHA CHALTA HOON",
                captionBottom = "DUAON MEIN YAAD",
                voiceText = "Acha chalta hoon, duaon mein yaad rakhna!",
                soundEffectKey = MemeSoundEffect.SAD_VIOLIN_MOYE.key,
                emojis = "🫡,💔",
                animationStyle = StickerAnimationStyle.PULSE.name,
                accentColorHex = "#FF3B8D",
                bgDrawableName = DRAWABLE_SAD_MOYE,
                orderIndex = 2
            ),
            StickerEntity(
                id = "${pack2Id}_4",
                packId = pack2Id,
                fileName = "chai_4.webp",
                captionTop = "LAHORE DA PAWA",
                captionBottom = "FULL SWAG 🔥",
                voiceText = "Lahore da pawa, full desi swag!",
                soundEffectKey = MemeSoundEffect.SIGMA_PHONK.key,
                emojis = "🔥,🕺",
                animationStyle = StickerAnimationStyle.SPIN_POP.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_CHAI_VIBES,
                orderIndex = 3
            ),
            StickerEntity(
                id = "${pack2Id}_5",
                packId = pack2Id,
                fileName = "chai_5.webp",
                captionTop = "BHAI YEH KYA HAI",
                captionBottom = "SHOCK LAG GAYA 😱",
                voiceText = "Bhai yeh kya ho gaya! Shock lag gaya!",
                soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                emojis = "😱,⚡",
                animationStyle = StickerAnimationStyle.GLITCH_SHAKE.name,
                accentColorHex = "#8B5CF6",
                bgDrawableName = DRAWABLE_SHOCKED_BRO,
                orderIndex = 4
            ),
            StickerEntity(
                id = "${pack2Id}_6",
                packId = pack2Id,
                fileName = "chai_6.webp",
                captionTop = "YAAR TUM REHNE DO",
                captionBottom = "TUMSE NA HO PAYEGA",
                voiceText = "Beta tumse na ho payega, rehne do!",
                soundEffectKey = MemeSoundEffect.COMEDY_DRUM.key,
                emojis = "🤦,😂",
                animationStyle = StickerAnimationStyle.NEON_GLOW.name,
                accentColorHex = "#00E5FF",
                bgDrawableName = DRAWABLE_LAUGHING_ROAST,
                orderIndex = 5
            )
        )

        val pack3Id = "pack_sigmaog_roast"
        val pack3 = StickerPackEntity(
            id = pack3Id,
            name = "SigmaOG Roast",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Savage Roast",
            description = "Ultimate Sigma mindset & savage Vinglish group-chat comebacks with Phonk & Vine Boom SFX.",
            isAnimated = true,
            isVoiced = true,
            isTrending = true,
            trendSource = "X & Insta Memes",
            trendHeatScore = 96,
            isDownloadedOffline = false,
            coverDrawableName = DRAWABLE_SMUG_SIGMA,
            createdAt = now - 2000
        )
        val pack3Stickers = listOf(
            StickerEntity(
                id = "${pack3Id}_1",
                packId = pack3Id,
                fileName = "sigma_1.webp",
                captionTop = "LEVEL SABKE",
                captionBottom = "NIKLENGE 👑",
                voiceText = "Level sabke niklenge, par niklenge uske jo khada rahega!",
                soundEffectKey = MemeSoundEffect.SIGMA_PHONK.key,
                emojis = "👑,🔥",
                animationStyle = StickerAnimationStyle.NEON_GLOW.name,
                accentColorHex = "#FF3B8D",
                bgDrawableName = DRAWABLE_SMUG_SIGMA,
                orderIndex = 0
            ),
            StickerEntity(
                id = "${pack3Id}_2",
                packId = pack3Id,
                fileName = "sigma_2.webp",
                captionTop = "HEAVY DRIVER HO",
                captionBottom = "BADE HEAVY BHAI 🚗",
                voiceText = "Tum toh bade heavy driver ho bhai!",
                soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                emojis = "🚗,😎",
                animationStyle = StickerAnimationStyle.BOUNCE.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_SIGMA_ROAST,
                orderIndex = 1
            ),
            StickerEntity(
                id = "${pack3Id}_3",
                packId = pack3Id,
                fileName = "sigma_3.webp",
                captionTop = "SAMAJH RAHE HO?",
                captionBottom = "SAMAJH RAHE HO NA 😏",
                voiceText = "Samajh rahe ho? Samajh rahe ho na!",
                soundEffectKey = MemeSoundEffect.BRUH_DROP.key,
                emojis = "😏,👀",
                animationStyle = StickerAnimationStyle.PULSE.name,
                accentColorHex = "#00E5FF",
                bgDrawableName = DRAWABLE_CHAI_UNCLE,
                orderIndex = 2
            ),
            StickerEntity(
                id = "${pack3Id}_4",
                packId = pack3Id,
                fileName = "sigma_4.webp",
                captionTop = "PAISA BARBAAD",
                captionBottom = "PURE LOSS 📉",
                voiceText = "Paisa barbaad! Ekdum total loss!",
                soundEffectKey = MemeSoundEffect.SAD_VIOLIN_MOYE.key,
                emojis = "📉,💸",
                animationStyle = StickerAnimationStyle.SPIN_POP.name,
                accentColorHex = "#EF4444",
                bgDrawableName = DRAWABLE_PAISA_BARBAAD,
                orderIndex = 3
            ),
            StickerEntity(
                id = "${pack3Id}_5",
                packId = pack3Id,
                fileName = "sigma_5.webp",
                captionTop = "ROAST COMPLETE",
                captionBottom = "EMOTIONAL DAMAGE 💀",
                voiceText = "Emotional damage! Full roast complete!",
                soundEffectKey = MemeSoundEffect.COMEDY_DRUM.key,
                emojis = "💀,🔥",
                animationStyle = StickerAnimationStyle.GLITCH_SHAKE.name,
                accentColorHex = "#FFB300",
                bgDrawableName = DRAWABLE_LAUGHING_ROAST,
                orderIndex = 4
            ),
            StickerEntity(
                id = "${pack3Id}_6",
                packId = pack3Id,
                fileName = "sigma_6.webp",
                captionTop = "GG EASY CLUTCH",
                captionBottom = "SQUAD CARRY 🏆",
                voiceText = "GG easy! Pure squad carry kar diya!",
                soundEffectKey = MemeSoundEffect.CRICKET_ROAR.key,
                emojis = "🎮,🏆",
                animationStyle = StickerAnimationStyle.BOUNCE.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_CRICKET_HYPE,
                orderIndex = 5
            )
        )

        return listOf(
            realPack to realPackStickers,
            pack1 to pack1Stickers,
            pack2 to pack2Stickers,
            pack3 to pack3Stickers
        )
    }

    /**
     * Essential Daily Greetings (Assalamualaikum, Walaikum Assalam, I Love U, Hy, Good, OK, Sad, Crying, Laughing),
     * All-Emotions Emoji Pack, and True Animated Emojis & Greetings pack.
     */
    fun buildEssentialGreetingAndEmojiPacks(): List<Pair<StickerPackEntity, List<StickerEntity>>> {
        val now = System.currentTimeMillis()

        // 1. General Greetings & Daily Chat Pack (16 essential everyday stickers — pinned #1 at top of Sticker Packs)
        val greetPackId = "pack_daily_greetings_chat"
        val greetPack = StickerPackEntity(
            id = greetPackId,
            name = "General Greetings & Daily Chat",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Greetings & Chat",
            description = "Top essential WhatsApp chat greetings: Assalamualaikum, Walaikum Assalam, I Love U, Hy, Good, OK, Thank You, JazakAllah, MashAllah, Sorry, Welcome, Good Morning & Night!",
            isAnimated = false,
            isVoiced = false,
            isTrending = true,
            trendSource = "Daily Essentials",
            trendHeatScore = 100,
            isDownloadedOffline = true,
            coverDrawableName = "",
            createdAt = now + 5000
        )
        data class StickerSpec(
            val top: String,
            val bottom: String,
            val emojis: String,
            val accent: String,
            val anim: StickerAnimationStyle,
            val sfx: MemeSoundEffect
        )
        val greetSpecs = listOf(
            StickerSpec("ASSALAMUALAIKUM", "PEACE & BLESSINGS", "🤲,✨,🌙", "#25D366", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("WALAIKUM ASSALAM", "KAISE HO BRO?", "✨,🤝,💚", "#10B981", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("I LOVE YOU", "ALWAYS & FOREVER", "❤️,🥰,💖", "#FF3B8D", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("HY!", "HELLO THERE!", "👋,😊,✨", "#00E5FF", StickerAnimationStyle.WOBBLE, MemeSoundEffect.AIRHORN_HYPE),
            StickerSpec("GOOD", "VERY NICE!", "👍,⭐,💚", "#25D366", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CRICKET_ROAR),
            StickerSpec("OK", "DONE & SET", "👌,✅,⚡", "#FFB300", StickerAnimationStyle.SPIN_POP, MemeSoundEffect.VINE_BOOM),
            StickerSpec("SAD", "FEELING LOW", "🥺,💔,🌧️", "#3B82F6", StickerAnimationStyle.WOBBLE, MemeSoundEffect.SAD_VIOLIN_MOYE),
            StickerSpec("CRYING", "TOO EMOTIONAL", "😭,💧,💔", "#00B4D8", StickerAnimationStyle.GLITCH_SHAKE, MemeSoundEffect.SAD_VIOLIN_MOYE),
            StickerSpec("LAUGHING", "HAHA SO FUNNY", "😂,🤣,💀", "#FFB300", StickerAnimationStyle.BOUNCE, MemeSoundEffect.COMEDY_DRUM),
            StickerSpec("THANK YOU", "SHUKRIYA!", "🙏,💐,✨", "#A855F7", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("GOOD MORNING", "HAVE A GREAT DAY", "☀️,🌻,☕", "#F59E0B", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("GOOD NIGHT", "SWEET DREAMS", "🌙,⭐,😴", "#6366F1", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("JAZAKALLAH", "MAY ALLAH BLESS U", "🤲,💚,🌟", "#25D366", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("MASHALLAH", "SO BEAUTIFUL!", "✨,🤍,🌙", "#10B981", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("SORRY", "MAF KAR DO YAAR", "🥺,🙏,💛", "#F59E0B", StickerAnimationStyle.WOBBLE, MemeSoundEffect.SAD_VIOLIN_MOYE),
            StickerSpec("WELCOME", "KHUSH AMDEED!", "🎉,🤗,✨", "#00E5FF", StickerAnimationStyle.SPIN_POP, MemeSoundEffect.AIRHORN_HYPE)
        )
        val greetStickers = greetSpecs.mapIndexed { idx, spec ->
            StickerEntity(
                id = "${greetPackId}_${idx + 1}",
                packId = greetPackId,
                fileName = "greet_${idx + 1}.webp",
                captionTop = spec.top,
                captionBottom = spec.bottom,
                voiceText = spec.top,
                soundEffectKey = spec.sfx.key,
                emojis = spec.emojis,
                animationStyle = spec.anim.name,
                accentColorHex = spec.accent,
                bgDrawableName = "",
                orderIndex = idx
            )
        }

        // 2. All Emotions Emoji Pack (16 stickers covering every emotion & reaction)
        val emojiPackId = "pack_all_emotions_emojis"
        val emojiPack = StickerPackEntity(
            id = emojiPackId,
            name = "All Emotions Emoji Pack",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Emoji Packs",
            description = "Every emoji emotion for WhatsApp: Laughing, Crying, Love, Heart Eyes, Sad, Angry, Shocked, Cool, Thinking, Good, OK, Fire, Party & more!",
            isAnimated = false,
            isVoiced = false,
            isTrending = true,
            trendSource = "All Emojis",
            trendHeatScore = 99,
            isDownloadedOffline = true,
            coverDrawableName = "",
            createdAt = now + 2400
        )
        val emojiSpecs = listOf(
            StickerSpec("LAUGHING", "ROFL HAHA", "😂,🤣", "#FFB300", StickerAnimationStyle.BOUNCE, MemeSoundEffect.COMEDY_DRUM),
            StickerSpec("CRYING", "SO SAD", "😭,💧", "#00B4D8", StickerAnimationStyle.WOBBLE, MemeSoundEffect.SAD_VIOLIN_MOYE),
            StickerSpec("I LOVE U", "PURE LOVE", "❤️,💖", "#FF3B8D", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("HEART EYES", "SO AMAZING", "😍,✨", "#F43F5E", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("SO CUTE", "LOVELY VIBES", "🥰,🌸", "#EC4899", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("SAD MOOD", "MISS YOU", "😢,🌧️", "#3B82F6", StickerAnimationStyle.WOBBLE, MemeSoundEffect.SAD_VIOLIN_MOYE),
            StickerSpec("ANGRY", "SO MAD!", "😡,🔥", "#EF4444", StickerAnimationStyle.GLITCH_SHAKE, MemeSoundEffect.VINE_BOOM),
            StickerSpec("SHOCKED", "NO WAY!", "😱,⚡", "#8B5CF6", StickerAnimationStyle.GLITCH_SHAKE, MemeSoundEffect.VINE_BOOM),
            StickerSpec("COOL BOSS", "FULL SWAG", "😎,👑", "#25D366", StickerAnimationStyle.NEON_GLOW, MemeSoundEffect.SIGMA_PHONK),
            StickerSpec("THINKING", "HMM WAIT...", "🤔,💭", "#F59E0B", StickerAnimationStyle.WOBBLE, MemeSoundEffect.BRUH_DROP),
            StickerSpec("GOOD JOB", "WELL DONE", "👍,⭐", "#25D366", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CRICKET_ROAR),
            StickerSpec("OK BRO", "ALL GOOD", "👌,✅", "#10B981", StickerAnimationStyle.SPIN_POP, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("ON FIRE", "TOO LIT!", "🔥,💥", "#FF6B00", StickerAnimationStyle.PULSE, MemeSoundEffect.AIRHORN_HYPE),
            StickerSpec("CLAPPING", "BRAVO!", "👏,🎉", "#00E5FF", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CRICKET_ROAR),
            StickerSpec("MIND BLOWN", "UNBELIEVABLE", "🤯,💥", "#A855F7", StickerAnimationStyle.GLITCH_SHAKE, MemeSoundEffect.VINE_BOOM),
            StickerSpec("PARTY TIME", "CELEBRATE!", "🥳,🎊", "#FF3B8D", StickerAnimationStyle.SPIN_POP, MemeSoundEffect.AIRHORN_HYPE)
        )
        val emojiStickers = emojiSpecs.mapIndexed { idx, spec ->
            StickerEntity(
                id = "${emojiPackId}_${idx + 1}",
                packId = emojiPackId,
                fileName = "emoji_${idx + 1}.webp",
                captionTop = spec.top,
                captionBottom = spec.bottom,
                voiceText = spec.top,
                soundEffectKey = spec.sfx.key,
                emojis = spec.emojis,
                animationStyle = spec.anim.name,
                accentColorHex = spec.accent,
                bgDrawableName = "",
                orderIndex = idx
            )
        }

        // 3. True Animated WebP Emojis & Greetings Pack (8 genuine multi-frame Animated WebP stickers!)
        val animPackId = "pack_animated_emojis_greetings"
        val animPack = StickerPackEntity(
            id = animPackId,
            name = "Animated Emojis & Greetings",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Animated",
            description = "True moving Animated WebP WhatsApp stickers: Assalamualaikum, Walaikum Assalam, I Love U, Hy, Laughing, Crying, OK & Good!",
            isAnimated = true,
            isVoiced = false,
            isTrending = true,
            trendSource = "Animated Emojis",
            trendHeatScore = 100,
            isDownloadedOffline = true,
            coverDrawableName = "",
            createdAt = now + 2800
        )
        val animSpecs = listOf(
            StickerSpec("ASSALAMUALAIKUM", "PEACE BE UPON YOU", "🤲,✨", "#25D366", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("WALAIKUM ASSALAM", "BLESSINGS ALWAYS", "✨,💚", "#10B981", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("I LOVE YOU", "FOREVER ❤️", "❤️,💖", "#FF3B8D", StickerAnimationStyle.PULSE, MemeSoundEffect.CHAI_CHIME),
            StickerSpec("HY!", "HELLO FRIEND", "👋,😊", "#00E5FF", StickerAnimationStyle.WOBBLE, MemeSoundEffect.AIRHORN_HYPE),
            StickerSpec("LAUGHING", "HAHAHA ROFL", "😂,🤣", "#FFB300", StickerAnimationStyle.BOUNCE, MemeSoundEffect.COMEDY_DRUM),
            StickerSpec("CRYING", "SO EMOTIONAL", "😭,💧", "#3B82F6", StickerAnimationStyle.GLITCH_SHAKE, MemeSoundEffect.SAD_VIOLIN_MOYE),
            StickerSpec("OK", "ALL SET!", "👌,✅", "#FFB300", StickerAnimationStyle.SPIN_POP, MemeSoundEffect.VINE_BOOM),
            StickerSpec("GOOD", "SUPERB!", "👍,🔥", "#25D366", StickerAnimationStyle.BOUNCE, MemeSoundEffect.CRICKET_ROAR)
        )
        val animStickers = animSpecs.mapIndexed { idx, spec ->
            StickerEntity(
                id = "${animPackId}_${idx + 1}",
                packId = animPackId,
                fileName = "anim_emoji_${idx + 1}.webp",
                captionTop = spec.top,
                captionBottom = spec.bottom,
                voiceText = spec.top,
                soundEffectKey = spec.sfx.key,
                emojis = spec.emojis,
                animationStyle = spec.anim.name,
                accentColorHex = spec.accent,
                bgDrawableName = "",
                orderIndex = idx
            )
        }

        // 4. Broke Month-End & Sad Moye Pack (exact ID parity with website pack_sad_month_end)
        val sadMonthPackId = "pack_sad_month_end"
        val sadMonthPack = StickerPackEntity(
            id = sadMonthPackId,
            name = "Broke Month-End & Sad Moye",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Relatable Pain",
            description = "Empty pockets, blue-ticked messages, and dramatic Sad Moye reactions when salary hasn't hit yet.",
            isAnimated = false,
            isVoiced = true,
            isTrending = true,
            trendSource = "Desi Relatable",
            trendHeatScore = 95,
            isDownloadedOffline = true,
            coverDrawableName = DRAWABLE_PAISA_BARBAAD,
            createdAt = now + 1800
        )
        val sadMonthStickers = listOf(
            StickerEntity(
                id = "${sadMonthPackId}_1",
                packId = sadMonthPackId,
                fileName = "month_1.webp",
                captionTop = "PAISA BARBAAD",
                captionBottom = "MONTH END VIBES",
                voiceText = "Paisa barbaad, month end aa gaya bhai!",
                soundEffectKey = MemeSoundEffect.SAD_VIOLIN_MOYE.key,
                emojis = "💸,😭",
                animationStyle = StickerAnimationStyle.GLITCH_SHAKE.name,
                accentColorHex = "#EF4444",
                bgDrawableName = DRAWABLE_PAISA_BARBAAD,
                orderIndex = 0
            ),
            StickerEntity(
                id = "${sadMonthPackId}_2",
                packId = sadMonthPackId,
                fileName = "month_2.webp",
                captionTop = "SEEN & IGNORED",
                captionBottom = "MOYE MOYE AGAIN",
                voiceText = "Seen pe chhod diya, moye moye!",
                soundEffectKey = MemeSoundEffect.SAD_VIOLIN_MOYE.key,
                emojis = "🥺,💔",
                animationStyle = StickerAnimationStyle.WOBBLE.name,
                accentColorHex = "#00E5FF",
                bgDrawableName = DRAWABLE_SAD_MOYE,
                orderIndex = 1
            ),
            StickerEntity(
                id = "${sadMonthPackId}_3",
                packId = sadMonthPackId,
                fileName = "month_3.webp",
                captionTop = "UDHAAR CHAHIYE",
                captionBottom = "KAL PAKKA WAPAS",
                voiceText = "Bhai thoda udhaar de de, kal pakka wapas!",
                soundEffectKey = MemeSoundEffect.BRUH_DROP.key,
                emojis = "🙏,😅",
                animationStyle = StickerAnimationStyle.BOUNCE.name,
                accentColorHex = "#FFB300",
                bgDrawableName = DRAWABLE_CHAI_UNCLE,
                orderIndex = 2
            ),
            StickerEntity(
                id = "${sadMonthPackId}_4",
                packId = sadMonthPackId,
                fileName = "month_4.webp",
                captionTop = "FREE KHANA MILA",
                captionBottom = "MOOD INSTANT HAPPY",
                voiceText = "Free biryani mili, mood instant happy!",
                soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                emojis = "🍛,😍",
                animationStyle = StickerAnimationStyle.PULSE.name,
                accentColorHex = "#25D366",
                bgDrawableName = DRAWABLE_BIRYANI_BOSS,
                orderIndex = 3
            ),
            StickerEntity(
                id = "${sadMonthPackId}_5",
                packId = sadMonthPackId,
                fileName = "month_5.webp",
                captionTop = "ZERO BALANCE",
                captionBottom = "SALARY KAB AAYEGI",
                voiceText = "Account zero balance, salary kab aayegi!",
                soundEffectKey = MemeSoundEffect.BRUH_DROP.key,
                emojis = "😱,💳",
                animationStyle = StickerAnimationStyle.GLITCH_SHAKE.name,
                accentColorHex = "#FF3B8D",
                bgDrawableName = DRAWABLE_SHOCKED_BRO,
                orderIndex = 4
            ),
            StickerEntity(
                id = "${sadMonthPackId}_6",
                packId = sadMonthPackId,
                fileName = "month_6.webp",
                captionTop = "BILL KAUN DEGA",
                captionBottom = "WALLET GHAR PE HAI",
                voiceText = "Mera wallet ghar pe reh gaya bro!",
                soundEffectKey = MemeSoundEffect.COMEDY_DRUM.key,
                emojis = "😎,😂",
                animationStyle = StickerAnimationStyle.SPIN_POP.name,
                accentColorHex = "#FFB300",
                bgDrawableName = DRAWABLE_SMUG_SIGMA,
                orderIndex = 5
            )
        )

        return listOf(
            animPack to animStickers,
            greetPack to greetStickers,
            emojiPack to emojiStickers,
            sadMonthPack to sadMonthStickers
        )
    }
}
