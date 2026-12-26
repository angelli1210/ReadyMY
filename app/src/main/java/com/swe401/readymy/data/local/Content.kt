package com.swe401.readymy.data.local

import com.swe401.readymy.R
import com.swe401.readymy.data.model.ChecklistItem
import com.swe401.readymy.data.model.Difficulty
import com.swe401.readymy.data.model.Difficulty.EASY
import com.swe401.readymy.data.model.Difficulty.HARD
import com.swe401.readymy.data.model.Difficulty.MEDIUM
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.DisasterId.EARTHQUAKE
import com.swe401.readymy.data.model.DisasterId.FIRE
import com.swe401.readymy.data.model.DisasterId.FLOOD
import com.swe401.readymy.data.model.DisasterId.HAZE
import com.swe401.readymy.data.model.DisasterId.LANDSLIDE
import com.swe401.readymy.data.model.GuideSection
import com.swe401.readymy.data.model.NearbyPlace
import com.swe401.readymy.data.model.OfficialLink
import com.swe401.readymy.data.model.PhotoCredit
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.data.model.QuestionType.MULTIPLE_CHOICE
import com.swe401.readymy.data.model.QuestionType.SCENARIO
import com.swe401.readymy.data.model.QuestionType.TRUE_FALSE
import com.swe401.readymy.data.model.Tip
import com.swe401.readymy.data.model.Video
import com.swe401.readymy.domain.level

/**
 * All the content the app shows, stored inside the app so it can be read without a network: safety guides,
 * video links, quiz questions, the go-bag checklist, daily tips, official links and photo credits.
 * In multiple-choice and scenario questions the correct option is written first (answer 0). The quiz shuffles
 * the options before showing them.
 */
object Content {
    const val APIMS_URL = "https://eqms.doe.gov.my/APIMS/main"
    const val EMERGENCY_NOTE = "Emergency: 999 (mobile 112) · BOMBA 994"

    /**
     * The safety guide for each disaster: short sections of bullet points, each with a photo.
     * Assignment brief, feature: Educational Videos and Images.
     */
    val guides: Map<DisasterId, List<GuideSection>> = mapOf(
        HAZE to listOf(
            GuideSection("API levels", listOf(
                "0–50 Good",
                "51–100 Moderate",
                "101–200 Unhealthy",
                "201–300 Very unhealthy",
                "300+ Hazardous",
            ), R.drawable.photo_haze_api),
            GuideSection("School rules", listOf(
                "Over 100: no outdoor activities at school",
                "200: schools close (National Haze Action Plan)",
                "Parents can tell the school and keep their child at home",
            ), R.drawable.photo_haze_school),
            GuideSection("What to do", listOf(
                "Check the API at APIMS before outdoor activities",
                "Follow school and NADMA announcements",
                "Wear a mask that covers your nose and mouth when you go outside",
            ), R.drawable.photo_haze_mask),
        ),
        FLOOD to listOf(
            GuideSection("Before", listOf(
                "Sign up for local alerts and listen to weather warnings from MET Malaysia",
                "Make a family evacuation plan, including pets, and practise your route",
                "Store non-perishable food and enough water for several days",
                "Keep important documents in a waterproof container and keep digital copies",
                "Move valuables to higher places and keep drains clear",
            ), R.drawable.photo_flood_before),
            GuideSection("During", listOf(
                "Leave straight away when told to evacuate, and never drive around barricades",
                "Turn Around, Don't Drown: do not walk, swim or drive through flood water",
                "Just 15 cm of moving water can knock you down, and 30 cm can sweep a car away",
                "If your car is trapped in moving water, stay inside; if water rises inside, get on the roof",
                "If trapped in a building, go to the highest floor, not a closed attic",
                "Keep listening to alerts and local news",
            ), R.drawable.photo_flood_during),
            GuideSection("After", listOf(
                "Go home only when the authorities say it is safe",
                "Children should not help with flood clean-up",
                "Watch out for snakes and animals that came in with the water",
                "Do not touch wet electrical equipment or stand in water",
                "Flood water can be dirty and can carry electric current from damaged wires",
            ), R.drawable.photo_flood_after),
        ),
        LANDSLIDE to listOf(
            GuideSection("Before", listOf(
                "Prepare an emergency kit and a family plan, and sign up for alerts",
                "Learn the warning signs: new cracks in walls, tiles, the ground or roads",
                "Tilting fences, retaining walls, poles or trees, and doors or windows that stick for the first time",
                "A stream that suddenly rises, falls or turns muddy",
                "If you feel unsafe, leave",
            ), R.drawable.photo_landslide_before),
            GuideSection("During", listOf(
                "Stay alert during heavy rain: most landslide deaths happen while people are asleep",
                "Listen for trees cracking, boulders knocking and a low rumble that grows louder",
                "Do not wait to be sure: by the time you see a debris flow it may be too late",
                "Do not cross roads or bridges with flowing water or mud",
                "Move out of the path as quickly as possible and avoid river valleys and low areas",
            ), R.drawable.photo_landslide_during),
            GuideSection("After", listOf(
                "Stay away from the slide area, because more landslides can follow",
                "Watch for flooding, which can follow a landslide",
                "Check for injured people from outside the slide area and tell rescuers where they are",
                "Report broken power lines and damaged roads",
            ), R.drawable.photo_landslide_after),
        ),
        FIRE to listOf(
            GuideSection("Before", listOf(
                "Have smoke alarms on every level, change the batteries twice a year and replace alarms every 10 years",
                "Know two ways out of every room and practise your escape twice a year, also in the dark",
                "Never leave cooking unattended",
                "Keep candles 30 cm and heaters 1 m away from anything that can burn",
                "Never use a stove or oven to heat your home",
            ), R.drawable.photo_fire_before),
            GuideSection("During", listOf(
                "A small flame can become a major fire in less than 30 seconds, so get out fast",
                "Get low and crawl: smoke and toxic gases rise",
                "Feel a door with the back of your hand; if it is hot, use another way out",
                "If your clothes catch fire: Stop, Drop and Roll until the flames are out",
                "Cool a burn with cool water for 3 to 5 minutes and cover it with a clean, dry cloth",
                "Once outside, call 999 or BOMBA on 994 and give clear information",
            ), R.drawable.photo_fire_during),
            GuideSection("After", listOf(
                "Do not go back inside until the fire department says it is safe",
                "Never reconnect electricity or gas yourself",
            ), R.drawable.photo_fire_after),
        ),
        EARTHQUAKE to listOf(
            GuideSection("Before", listOf(
                "Practise earthquake drills with your family",
                "Make a family contact plan and choose a meeting place",
                "Keep food and water for several days, a torch, a fire extinguisher and a whistle",
                "Secure bookcases, fridges and TVs, and put heavy items on lower shelves",
            ), R.drawable.photo_earthquake_before),
            GuideSection("During", listOf(
                "Stay inside, do not stand in a doorway and do not run outside",
                "Drop onto your hands and knees",
                "Cover your head and neck and get under a sturdy table, or next to an inside wall away from windows",
                "Hold On until the shaking stops",
                "In bed: lie face down and cover your head and neck with a pillow",
                "Outdoors: move to an open area away from buildings, trees, streetlights and power lines",
            ), R.drawable.photo_earthquake_during),
            GuideSection("After", listOf(
                "Expect aftershocks: Drop, Cover, Hold On again if you feel one",
                "Leave damaged buildings and do not go back in",
                "If trapped, text or tap on a pipe or wall, use a whistle instead of shouting and cover your mouth",
                "Near the coast, move inland or to high ground as soon as the shaking stops",
                "Text messages may get through when calls do not",
            ), R.drawable.photo_earthquake_after),
        ),
    )

    /**
     * One safety video for each disaster, with its source and length. The link opens in YouTube or a browser.
     * Assignment brief, feature: Educational Videos and Images.
     */
    val videos: Map<DisasterId, List<Video>> = mapOf(
        HAZE to listOf(
            Video("Zaki Yamani - Kekal Sihat Semasa Jerebu", "MyHEALTHKKM (Ministry of Health Malaysia)", "1:00", "https://www.youtube.com/watch?v=FhPcBEC9cbA"),
        ),
        FLOOD to listOf(
            Video("PSA: Panduan Keselamatan Banjir", "FINAS Malaysia (with NADMA)", "1:01", "https://www.youtube.com/watch?v=tlEDQ6PZn3w"),
        ),
        LANDSLIDE to listOf(
            Video("Iklan Keselamatan Cerun JKR", "JKR Malaysia (Public Works Department)", "2:24", "https://www.youtube.com/watch?v=fxmzoqNk3Ko"),
        ),
        FIRE to listOf(
            Video("Jom belajar cara nak selamatkan diri semasa kebakaran", "Bomba Selangor (official JBPM channel)", "5:37", "https://www.youtube.com/watch?v=ldLL4mu3Coc"),
        ),
        EARTHQUAKE to listOf(
            Video("Langkah Keselamatan Semasa Gegaran Bumi (Gempa)", "Official APM (Civil Defence Force)", "1:18", "https://www.youtube.com/watch?v=A3G8TW5sebY"),
        ),
    )

    private fun q(
        id: String, d: DisasterId, diff: Difficulty, type: QuestionType,
        text: String, options: List<String>, answer: Int, explanation: String,
    ) = Question(id, d, diff, type, text, options, answer, explanation)

    private val TF = listOf("True", "False")
    private const val T = 0
    private const val F = 1

    val questions: List<Question> = listOf(
        q("haze_e1", HAZE, EASY, TRUE_FALSE,
            "When the Air Pollutant Index (API) is over 100, schools stop outdoor activities.", TF, T,
            "Over 100 the air is Unhealthy, so outdoor lessons and activities at school stop."),
        q("haze_e2", HAZE, EASY, TRUE_FALSE,
            "An API reading of 40 means the air quality is Good.", TF, T,
            "An API from 0 to 50 is in the Good band."),
        q("haze_e3", HAZE, EASY, TRUE_FALSE,
            "An API reading of 150 is in the Moderate band.", TF, F,
            "Moderate is 51 to 100. A reading of 150 is in the Unhealthy band (101 to 200)."),
        q("haze_m1", HAZE, MEDIUM, MULTIPLE_CHOICE,
            "Which band does an API reading of 250 fall into?",
            listOf("Very unhealthy", "Unhealthy", "Moderate", "Hazardous"), 0,
            "201 to 300 is Very unhealthy. Above 300 is Hazardous."),
        q("haze_m2", HAZE, MEDIUM, MULTIPLE_CHOICE,
            "At what API reading do schools in Malaysia close?",
            listOf("200", "50", "100", "500"), 0,
            "Under the National Haze Action Plan, schools close when the API reaches 200."),
        q("haze_m3", HAZE, MEDIUM, MULTIPLE_CHOICE,
            "Where can you check the official live Air Pollutant Index in Malaysia?",
            listOf(
                "APIMS, from the Department of Environment",
                "Guessing from how the sky looks",
                "Last week's school notice board",
                "A friend's post from yesterday",
            ), 0,
            "APIMS from the Department of Environment (DOE) shows the official live API readings."),
        q("haze_h1", HAZE, HARD, SCENARIO,
            "Your PE teacher plans a football match on the school field. You check APIMS and the API in your area is 130. What should happen?",
            listOf(
                "The match moves indoors or is called off, because over 100 means no outdoor activities",
                "The match goes ahead, because haze only matters above 300",
                "The school must close straight away",
                "Only students with asthma stay inside",
            ), 0,
            "130 is in the Unhealthy band. Over 100, outdoor activities stop. Schools close at 200."),
        q("haze_h2", HAZE, HARD, SCENARIO,
            "On a school day the API in your town reaches 210. What does the National Haze Action Plan say?",
            listOf(
                "Schools close",
                "Outdoor activities carry on as normal",
                "Only sports day is cancelled",
                "Nothing changes until the API reaches 300",
            ), 0,
            "When the API reaches 200, schools close. 201 to 300 is Very unhealthy."),

        q("flood_e1", FLOOD, EASY, TRUE_FALSE,
            "Moving flood water only 15 cm deep can knock you down.", TF, T,
            "Just 15 cm of moving water can knock a person over. Turn Around, Don't Drown!"),
        q("flood_e2", FLOOD, EASY, TRUE_FALSE,
            "It is safe to walk through flood water if you can still see the road.", TF, F,
            "Do not walk, swim or drive through flood water. It can be deeper and faster than it looks."),
        q("flood_e3", FLOOD, EASY, TRUE_FALSE,
            "Children should help clean up mud and water after a flood.", TF, F,
            "Children should not take part in flood clean-up. Flood water can be dirty and carry electric current."),
        q("flood_m1", FLOOD, MEDIUM, MULTIPLE_CHOICE,
            "How deep does moving water need to be to sweep a car away?",
            listOf("30 cm", "1 m", "2 m", "3 m"), 0,
            "Just 30 cm of moving water can sweep a car away. Never drive into flood water."),
        q("flood_m2", FLOOD, MEDIUM, MULTIPLE_CHOICE,
            "Which safety slogan is about flood water?",
            listOf("Turn Around, Don't Drown", "Stop, Drop and Roll", "Drop, Cover, Hold On", "Get low and crawl"), 0,
            "Turn Around, Don't Drown: if a road is flooded, turn back and find another way."),
        q("flood_m3", FLOOD, MEDIUM, MULTIPLE_CHOICE,
            "Flood water is rising inside the building you are in. Where should you go?",
            listOf("The highest floor", "A closed attic", "The ground floor", "Outside, to swim to safety"), 0,
            "Go to the highest floor. Do not climb into a closed attic, where rising water can trap you. Go on the roof only if you must."),
        q("flood_h1", FLOOD, HARD, SCENARIO,
            "Your family's car is stuck in fast-moving flood water. Water starts to come inside the car. What should you do?",
            listOf(
                "Get on the roof of the car",
                "Stay in your seat and wait",
                "Open the door and walk to the roadside",
                "Start the engine and drive forward",
            ), 0,
            "If your car is trapped in moving water, stay inside. If water rises inside the car, get on the roof."),
        q("flood_h2", FLOOD, HARD, SCENARIO,
            "You return home after a flood once the authorities say it is safe. The floor is still wet and a fan is plugged in. What should you do?",
            listOf(
                "Leave it alone, because wet electrical items can give you a shock",
                "Unplug it with your bare hands",
                "Switch it on to help dry the room",
                "Stand in the water and carry it outside",
            ), 0,
            "Do not touch wet electrical equipment or stand in water. Flood water can carry electric current from damaged wires."),

        q("landslide_e1", LANDSLIDE, EASY, TRUE_FALSE,
            "Most landslide deaths happen while people are asleep.", TF, T,
            "Stay alert during heavy rain, especially at night. Listen to warnings."),
        q("landslide_e2", LANDSLIDE, EASY, TRUE_FALSE,
            "New cracks in walls, tiles or the ground can be a warning sign of a landslide.", TF, T,
            "New cracks, widening cracks in the ground or road, and tilting fences, poles or trees are warning signs."),
        q("landslide_e3", LANDSLIDE, EASY, TRUE_FALSE,
            "After a landslide it is safe to go and look at the slide area.", TF, F,
            "More landslides can follow. Stay away from the slide area."),
        q("landslide_m1", LANDSLIDE, MEDIUM, MULTIPLE_CHOICE,
            "You are in the path of a landslide. What should you do?",
            listOf(
                "Move out of its path as quickly as possible",
                "Go down into the river valley",
                "Stay where you are and wait",
                "Walk towards it to see how big it is",
            ), 0,
            "Get out of the path as fast as you can. Avoid river valleys and low-lying areas."),
        q("landslide_m2", LANDSLIDE, MEDIUM, MULTIPLE_CHOICE,
            "Which sound can warn you that a landslide is coming?",
            listOf("A low rumble that grows louder", "Birds singing", "A car horn", "Rain on the roof stopping"), 0,
            "Trees cracking, boulders knocking together and a low rumble that grows louder are warning signs."),
        q("landslide_m3", LANDSLIDE, MEDIUM, MULTIPLE_CHOICE,
            "What can follow a landslide?",
            listOf("Flooding", "Haze", "A heat wave", "Snow"), 0,
            "Floods can follow a landslide, so stay alert and keep listening to warnings."),
        q("landslide_h1", LANDSLIDE, HARD, SCENARIO,
            "It has rained heavily all night. The stream next to your house suddenly turns muddy and its water level drops. What should you do?",
            listOf(
                "Treat it as a warning and move away from the slope now",
                "Wait until you can see the mud flow before deciding",
                "Walk down to the stream to take a closer look",
                "Go back to sleep, because streams change all the time",
            ), 0,
            "A stream that suddenly rises, falls or turns muddy is a warning sign. Don't wait: by the time you see a debris flow it may be too late."),
        q("landslide_h2", LANDSLIDE, HARD, SCENARIO,
            "On your way home after a storm, the road ahead is covered by flowing mud and water. What should you do?",
            listOf(
                "Turn back and find another way",
                "Cross quickly before it gets worse",
                "Wait on the road right next to it",
                "Walk across holding a friend's hand",
            ), 0,
            "Do not cross roads or bridges with flowing water or mud. More debris can come down without warning."),

        q("fire_e1", FIRE, EASY, TRUE_FALSE,
            "A small flame can turn into a major fire in less than 30 seconds.", TF, T,
            "Fire spreads very fast. Get out as soon as you can and call 999."),
        q("fire_e2", FIRE, EASY, TRUE_FALSE,
            "In a smoky room you should stand up tall and run.", TF, F,
            "Get low and crawl. Smoke and toxic gases rise, so the cleaner air is near the floor."),
        q("fire_e3", FIRE, EASY, TRUE_FALSE,
            "If your clothes catch fire, you should Stop, Drop and Roll.", TF, T,
            "Stop, drop to the ground and roll until the flames are out. Running makes the fire worse."),
        q("fire_m1", FIRE, MEDIUM, MULTIPLE_CHOICE,
            "About how long does it take for a home fire to become life-threatening?",
            listOf("2 minutes", "10 minutes", "30 minutes", "1 hour"), 0,
            "In 2 minutes a fire can become life-threatening. In 5 minutes a whole house can be in flames."),
        q("fire_m2", FIRE, MEDIUM, MULTIPLE_CHOICE,
            "How long should you cool a burn with cool water?",
            listOf("3 to 5 minutes", "5 seconds", "1 hour", "Don't cool it, cover it straight away"), 0,
            "Cool the burn with cool water for 3 to 5 minutes, then cover it with a clean, dry cloth."),
        q("fire_m3", FIRE, MEDIUM, MULTIPLE_CHOICE,
            "How many ways out should you know for every room?",
            listOf("2", "1", "None, just wait for help", "5"), 0,
            "Know two ways out of every room and practise your escape plan twice a year."),
        q("fire_h1", FIRE, HARD, SCENARIO,
            "The smoke alarm goes off at night. You reach a closed door and it feels hot when you touch it with the back of your hand. What should you do?",
            listOf(
                "Use your other way out",
                "Open the door quickly and run through",
                "Hide under the bed",
                "Wait next to the door",
            ), 0,
            "If a door is hot or smoke is coming in around it, keep it closed and use your second way out."),
        q("fire_h2", FIRE, HARD, SCENARIO,
            "Your family got out of a house fire. Your brother wants to run back in for his phone before the firefighters say it is safe. What should you tell him?",
            listOf(
                "Stay out until the firefighters say it is safe",
                "Go in quickly while the smoke is thin",
                "Climb in through a window instead",
                "Switch the electricity back on first",
            ), 0,
            "Never go back in until the fire department says it is safe, and never reconnect electricity or gas yourself."),

        q("earthquake_e1", EARTHQUAKE, EASY, TRUE_FALSE,
            "During an earthquake you should stand in a doorway.", TF, F,
            "Stay away from doorways. Drop, Cover, Hold On under a sturdy table instead."),
        q("earthquake_e2", EARTHQUAKE, EASY, TRUE_FALSE,
            "If you are indoors when the shaking starts, you should stay inside.", TF, T,
            "Stay inside and do not run outside during the shaking. Drop, Cover, Hold On."),
        q("earthquake_e3", EARTHQUAKE, EASY, TRUE_FALSE,
            "Aftershocks can happen after the main earthquake.", TF, T,
            "If you feel an aftershock, Drop, Cover, Hold On again."),
        q("earthquake_m1", EARTHQUAKE, MEDIUM, MULTIPLE_CHOICE,
            "What are the three steps to stay safe during an earthquake?",
            listOf("Drop, Cover, Hold On", "Stop, Drop and Roll", "Turn Around, Don't Drown", "Run, Hide, Wait"), 0,
            "Drop to your hands and knees, cover your head and neck, and hold on until the shaking stops."),
        q("earthquake_m2", EARTHQUAKE, MEDIUM, MULTIPLE_CHOICE,
            "You are outdoors when an earthquake starts. Where should you go?",
            listOf(
                "An open area away from buildings, trees, streetlights and power lines",
                "Under a big tree",
                "Next to a tall building",
                "Under a power line",
            ), 0,
            "Outdoors, move to a clear area away from anything that could fall on you, then drop down."),
        q("earthquake_m3", EARTHQUAKE, MEDIUM, MULTIPLE_CHOICE,
            "You are trapped under fallen debris after an earthquake. What is the best way to get help?",
            listOf(
                "Blow a whistle or tap on a pipe or wall",
                "Shout as loudly as you can",
                "Light a match so people can see you",
                "Kick at the debris as hard as you can",
            ), 0,
            "Use a whistle or tap instead of shouting, and cover your mouth with your shirt to keep out dust. Send a text if you can."),
        q("earthquake_h1", EARTHQUAKE, HARD, SCENARIO,
            "You are in bed at night when strong shaking starts. What should you do?",
            listOf(
                "Stay in bed, lie face down and cover your head and neck with a pillow",
                "Run outside as fast as you can",
                "Stand in the bedroom doorway",
                "Take the lift downstairs",
            ), 0,
            "If you are in bed, stay there. Lie face down and protect your head and neck with a pillow."),
        q("earthquake_h2", EARTHQUAKE, HARD, SCENARIO,
            "You are at a beach in Sabah when strong shaking happens. The shaking has just stopped. What should you do next?",
            listOf(
                "Move inland or to high ground straight away",
                "Stay on the beach to watch the sea",
                "Go for a swim to cool down",
                "Sit on the sand and wait for news",
            ), 0,
            "Near the coast, move inland or to higher ground as soon as the shaking stops, in case a tsunami follows."),
    )

    val checklist: List<ChecklistItem> = listOf(
        ChecklistItem("water", "Drinking water (3 days)", NearbyPlace.CONVENIENCE),
        ChecklistItem("food", "Non-perishable food", NearbyPlace.SUPERMARKET),
        ChecklistItem("torch", "Torch + spare batteries", NearbyPlace.HARDWARE),
        ChecklistItem("powerbank", "Power bank", NearbyPlace.CONVENIENCE),
        ChecklistItem("firstaid", "First aid kit", NearbyPlace.PHARMACY),
        ChecklistItem("medication", "Personal medication", NearbyPlace.PHARMACY),
        ChecklistItem("n95", "N95 masks (haze)", NearbyPlace.PHARMACY),
        ChecklistItem("whistle", "Whistle", NearbyPlace.HARDWARE),
        ChecklistItem("waterproof_bag", "Waterproof bag for documents", NearbyPlace.HARDWARE),
        ChecklistItem("documents", "Copies of IC and important documents", null),
        ChecklistItem("cash", "Some cash", null),
        ChecklistItem("raincoat", "Raincoat", NearbyPlace.SUPERMARKET),
    )

    val tips: List<Tip> = listOf(
        Tip("Turn Around, Don't Drown: just 15 cm of moving water can knock you down.", "https://www.youtube.com/watch?v=tlEDQ6PZn3w"),
        Tip("Know two ways out of every room and practise your escape plan twice a year.", null),
        Tip("Check the Air Pollutant Index before outdoor activities. Over 100 means no outdoor activities at school.", null),
        Tip("In an earthquake: Drop, Cover, Hold On. Stay away from doorways.", "https://www.youtube.com/watch?v=A3G8TW5sebY"),
        Tip("Change smoke alarm batteries twice a year and replace the alarm every 10 years.", null),
        Tip("Keep important documents in a waterproof bag and keep digital copies.", null),
        Tip("Most landslide deaths happen while people sleep. Stay alert during heavy rain at night.", null),
        Tip("If your clothes catch fire: Stop, Drop and Roll until the flames are out.", null),
        Tip("Emergency: call 999, or 112 from a mobile. BOMBA: 994.", null),
        Tip("After an earthquake, a text message may get through when a call does not.", null),
        Tip("Keep candles at least 30 cm away from anything that can burn.", null),
    )

    val officialLinks: List<OfficialLink> = listOf(
        OfficialLink("NADMA (National Disaster Management Agency)", "https://www.nadma.gov.my/bm/"),
        OfficialLink("MET Malaysia (weather warnings)", "https://www.met.gov.my/"),
        OfficialLink("APIMS (live Air Pollutant Index)", "https://eqms.doe.gov.my/APIMS/main"),
        OfficialLink("JKM InfoBencana (evacuation centres)", "https://infobencanajkmv2.jkm.gov.my/landing/"),
    )

    val photoCredits: List<PhotoCredit> = listOf(
        PhotoCredit(R.drawable.photo_hero_haze, "Benjy8769", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Kuala_Lumpur_hazy_skyline_2019.jpg"),
        PhotoCredit(R.drawable.photo_hero_flood, "AiMediaMY", "CC BY 3.0", "https://commons.wikimedia.org/wiki/File:December_2021_Malaysian_floods_in_Klang.jpg"),
        PhotoCredit(R.drawable.photo_hero_landslide, "*angys*", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Landslide_section_of_A6_Perak_state_road.jpg"),
        PhotoCredit(R.drawable.photo_hero_fire, "Kistara", "CC0", "https://commons.wikimedia.org/wiki/File:Malaysia_Fire_and_Rescue_Mercedes_(1928)_truck.jpg"),
        PhotoCredit(R.drawable.photo_hero_earthquake, "D.W. Fisher-Freberg", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:2009_earthquake_damage_in_Padang_(11).JPG"),
        PhotoCredit(R.drawable.photo_flood_before, "George Armstrong", "Public domain", "https://commons.wikimedia.org/wiki/File:FEMA_-_10124_-_Photograph_by_George_Armstrong_taken_on_08-20-2004_in_Florida.jpg"),
        PhotoCredit(R.drawable.photo_flood_during, "Only Truth", "Public domain", "https://commons.wikimedia.org/wiki/File:Flood_13_Dec_2007_Mentakab.jpg"),
        PhotoCredit(R.drawable.photo_flood_after, "NPS", "Public domain", "https://commons.wikimedia.org/wiki/File:Flood_debris_on_Artists_Drive._(a3859a20-3fae-4342-9015-f4d7871c5105).jpg"),
        PhotoCredit(R.drawable.photo_landslide_before, "CEphoto, Uwe Aranas", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Malaysia_Traffic-signs_Warning-sign-04b.jpg"),
        PhotoCredit(R.drawable.photo_landslide_during, "NOIRLab/AURA/NSF", "CC BY 4.0", "https://commons.wikimedia.org/wiki/File:Landslide_Blocking_Road_(Landslide-blocking-road-CC).jpg"),
        PhotoCredit(R.drawable.photo_landslide_after, "*angys*", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Landslide_section_of_A6_Perak_state_road.jpg"),
        PhotoCredit(R.drawable.photo_fire_before, "Andy Mabbett", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:FireAngel_smoke_detector_system_-_2021-07-07_-_Andy_Mabbett_-_03.jpg"),
        PhotoCredit(R.drawable.photo_fire_during, "Alex Liivet from Chester, United Kingdom", "CC0", "https://commons.wikimedia.org/wiki/File:Old-style_fire_exit_sign_(26009222722).jpg"),
        PhotoCredit(R.drawable.photo_fire_after, "Andre Carrotflower", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Burned-out_houses_on_Glenwood_Avenue_in_the_aftermath_of_the_December_2022_blizzard,_Buffalo,_New_York_-_20230106.jpg"),
        PhotoCredit(R.drawable.photo_earthquake_during, "Rauno Kalda", "CC BY-SA 3.0 ee", "https://commons.wikimedia.org/wiki/File:Palamuse_kihelkonnakooli_klassiruum.jpg"),
        PhotoCredit(R.drawable.photo_earthquake_after, "D.W. Fisher-Freberg", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:2009_earthquake_damage_in_Padang_(11).JPG"),
        PhotoCredit(R.drawable.photo_haze_api, "Firdaus Latif", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:HAZE_strikes_Kuala_Lumpur_(7401601438).jpg"),
        PhotoCredit(R.drawable.photo_haze_school, "CEphoto, Uwe Aranas", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Kuala_Lumpur_Malaysia_Kuen-Cheng-High-School-02.jpg"),
        PhotoCredit(R.drawable.photo_haze_mask, "ASHillocks", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:3M_9132_N95_Mask.jpg"),
        PhotoCredit(R.drawable.photo_earthquake_before, "Giessauf A", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:VARTA_LED_Taschenlampe.jpg"),
    )
}
