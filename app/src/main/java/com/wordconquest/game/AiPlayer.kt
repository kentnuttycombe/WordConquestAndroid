package com.wordconquest.game

import kotlin.math.abs

/**
 * AI word search using depth-first search over the letter grid.
 * Matches the web version's aiFindWords() + aiChooseWord() logic.
 */
class AiPlayer(private val difficulty: AiDifficulty) {

    data class DifficultyConfig(
        val randomness: Int,
        val areaMult: Double,
        val lengthMult: Double,
        val topN: Int
    )

    private val diffConfigs = mapOf(
        AiDifficulty.EASY   to DifficultyConfig(1000, 0.3, 0.4, 20),
        AiDifficulty.MEDIUM to DifficultyConfig(600,  1.0, 1.0, 8),
        AiDifficulty.EXPERT to DifficultyConfig(200,  1.5, 1.2, 3)
    )

    /**
     * Find all valid word candidates using DFS on the grid.
     * [wordSet] and [prefixSet] control which words are valid.
     * [maxRange] is the max Manhattan distance between consecutive letters.
     */
    fun findWords(
        grid: Array<Array<String>>,
        gridSize: Int,
        wordSet: Set<String>,
        prefixSet: Set<String>,
        maxRange: Int = DEFAULT_MAX_RANGE,
        minLen: Int = MIN_WORD_LENGTH,
        maxLen: Int = 5,
        halfStart: Int = 0,         // Splitboard: AI starts from this column
        maxCandidates: Int = 0      // 0 = unlimited
    ): List<WordCandidate> {
        val found = mutableListOf<WordCandidate>()
        val visited = Array(gridSize) { BooleanArray(gridSize) }

        fun dfs(path: MutableList<CellPos>, word: String) {
            if (maxCandidates > 0 && found.size >= maxCandidates) return
            if (word.length >= minLen && wordSet.contains(word)) {
                found.add(WordCandidate(word, path.toList()))
            }
            if (word.length >= maxLen) return

            val last = path.last()
            for (r in 0 until gridSize) {
                for (c in halfStart until gridSize) {
                    if (maxCandidates > 0 && found.size >= maxCandidates) return
                    if (visited[r][c]) continue
                    if (grid[r][c].isEmpty()) continue
                    if (abs(r - last.row) + abs(c - last.col) > maxRange) continue

                    val nextWord = word + grid[r][c]
                    if (!prefixSet.contains(nextWord)) continue

                    visited[r][c] = true
                    path.add(CellPos(r, c))
                    dfs(path, nextWord)
                    path.removeAt(path.lastIndex)
                    visited[r][c] = false
                }
            }
        }

        for (r in 0 until gridSize) {
            for (c in halfStart until gridSize) {
                if (maxCandidates > 0 && found.size >= maxCandidates) break
                if (grid[r][c].isEmpty()) continue
                val letter = grid[r][c]
                if (!prefixSet.contains(letter)) continue
                visited[r][c] = true
                dfs(mutableListOf(CellPos(r, c)), letter)
                visited[r][c] = false
            }
        }

        return found
    }

    /**
     * Calculate approximate polygon area for a path using the Shoelace formula.
     * Uses cell indices directly (not pixel coordinates) for relative comparison.
     */
    fun calculateArea(path: List<CellPos>, cellPx: Int): Double {
        if (path.size < 3) return 0.0
        var area = 0.0
        for (i in path.indices) {
            val j = (i + 1) % path.size
            val xi = (path[i].col * cellPx + cellPx / 2).toDouble()
            val yi = (path[i].row * cellPx + cellPx / 2).toDouble()
            val xj = (path[j].col * cellPx + cellPx / 2).toDouble()
            val yj = (path[j].row * cellPx + cellPx / 2).toDouble()
            area += xi * yj - xj * yi
        }
        return Math.abs(area) / 2.0
    }

    /**
     * Choose the best word from candidates, applying difficulty-based scoring.
     * Matches web version's aiChooseWord() logic.
     */
    fun chooseBestWord(
        candidates: List<WordCandidate>,
        cellPx: Int,
        totalPixels: Int,
        questPower: String? = null
    ): WordCandidate? {
        val isHippo = questPower == "doubleturn"
        val isSquirrel = questPower == "range"
        val isTurtle = questPower == "superstrength"
        val isPanda = questPower == "splitboard"

        var filtered = candidates.toMutableList()

        // Hip Hop Hippo: cap territory at 10% per play
        if (isHippo) {
            val maxArea = totalPixels * 0.10
            filtered = filtered.filter { calculateArea(it.path, cellPx) <= maxArea }.toMutableList()
        }

        // Stretchy Squirrel: cap territory at 20% per play
        if (isSquirrel) {
            val maxArea = totalPixels * 0.20
            filtered = filtered.filter { calculateArea(it.path, cellPx) <= maxArea }.toMutableList()
        }

        // Tenacious Turtle: remove top 10% largest-area candidates
        if (isTurtle && filtered.size > 1) {
            val sorted = filtered.sortedByDescending { calculateArea(it.path, cellPx) }
            val cutoff = maxOf(1, (filtered.size * 0.1).toInt())
            val excluded = sorted.take(cutoff).toSet()
            filtered = filtered.filter { it !in excluded }.toMutableList()
        }

        // Filter to words with meaningful area (>= 3% of total pixels)
        val minArea = totalPixels * 0.03
        var withArea = filtered.filter { it.path.size >= 3 && calculateArea(it.path, cellPx) >= minArea }
        if (withArea.isEmpty()) withArea = filtered.filter { it.path.size >= 3 && calculateArea(it.path, cellPx) > 100 }
        if (withArea.isEmpty()) withArea = filtered.filter { it.path.size >= 3 }
        if (withArea.isEmpty()) return null

        val diff = diffConfigs[difficulty] ?: diffConfigs[AiDifficulty.MEDIUM]!!

        val scored = withArea.map { candidate ->
            val area = calculateArea(candidate.path, cellPx)
            val len = candidate.path.size

            var lengthBonus = when (difficulty) {
                AiDifficulty.EXPERT -> when {
                    len >= 5 -> 800.0
                    len == 4 -> 400.0
                    else -> 100.0
                }
                else -> when {
                    len == 4 -> 500.0
                    len == 3 -> 250.0
                    else -> 100.0
                }
            }
            lengthBonus *= diff.lengthMult

            // Distance bonus: easy=proximity, medium/expert=spread
            val avgDist = if (withArea.size > 1) {
                withArea.map { calculateArea(it.path, cellPx) }.average() / totalPixels
            } else 0.0

            val distBonus = when (difficulty) {
                AiDifficulty.EASY -> (DEFAULT_MAX_RANGE - avgDist) * 200
                else -> avgDist * 300
            }

            val baseScore = area * diff.areaMult + lengthBonus + distBonus
            val noise = (Math.random() * diff.randomness * 2) - diff.randomness
            candidate.copy(score = baseScore + noise)
        }

        // Take top N, pick best
        return scored.sortedByDescending { it.score }
            .take(diff.topN)
            .maxByOrNull { it.score }
    }

    companion object {
        /**
         * Build word set and prefix set from raw word list string.
         */
        fun buildWordSets(raw: String): Pair<Set<String>, Set<String>> {
            val wordSet = raw.trim().split("\\s+".toRegex())
                .map { it.uppercase() }
                .filter { it.isNotEmpty() }
                .toHashSet()
            val prefixSet = HashSet<String>()
            for (w in wordSet) {
                for (i in 1..w.length) {
                    prefixSet.add(w.substring(0, i))
                }
            }
            return wordSet to prefixSet
        }

        /**
         * Build condor word sets (words made from CONCEITED+CONDOR letters: C,O,N,E,I,T,D,R)
         */
        fun buildCondorWordSets(): Pair<Set<String>, Set<String>> {
            val allowed = setOf('C','O','N','E','I','T','D','R')
            // Use the main AI word list filtered to condor letters
            val condorWords = AI_WORDS_RAW.trim().split("\\s+".toRegex())
                .map { it.uppercase() }
                .filter { w -> w.length >= 6 && w.all { it in allowed } }
                .toHashSet()
            val prefixSet = HashSet<String>()
            for (w in condorWords) {
                for (i in 1..w.length) prefixSet.add(w.substring(0, i))
            }
            return condorWords to prefixSet
        }

        /**
         * Build number word sets for Nerdy Newt.
         */
        fun buildNewtWordSets(): Pair<Set<String>, Set<String>> {
            val prefixSet = HashSet<String>()
            for (w in NEWT_NUMBER_WORDS) {
                for (i in 1..w.length) prefixSet.add(w.substring(0, i))
            }
            return NEWT_NUMBER_WORDS to prefixSet
        }

        // Penguin science words — long list loaded from assets at runtime
    }
}

// ===== AI word list (~2500 common words, matches web version) =====
const val AI_WORDS_RAW = "ace act add age ago aid aim air all ant ape apt arc are ark arm art ash ask ate awe axe bad bag ban bar bat bay bed bet bid big bin bit bog bow box boy bud bug bun bus but buy cab can cap car cat cop cot cow cry cub cup cut dab dad dam day den dew did dig dim dip dog dot dry dub dud due dug dun duo dye ear eat eel egg ego elm emu end era eve ewe eye fab fad fan far fat fax fed fee few fig fin fir fit fix fly foe fog for fox fry fun fur gag gal gap gas gel gem get gig gin god got gum gun gut guy gym had ham has hat hay hen her hew hid him hip his hit hog hop hot how hub hue hug hum hut ice icy ill imp ink inn ion ire ivy jab jag jam jar jaw jay jet jig job jog jot joy jug jut keg ken key kid kin kit lab lad lag lap law lay lea led leg let lid lie lip lit log lot low lug mad man map mar mat maw may men met mid mix mob mod mop mow mud mug mum nab nag nap nay net new nil nip nit nod nor not now nun nut oak oar oat odd ode off oft oil old one opt orb ore our out owe owl own pad pal pan pat paw pay pea peg pen per pet pew pie pig pin pit ply pod pop pot pow pox pro pry pub pug pun pup pus put rag ram ran rap rat raw ray red ref rib rid rig rim rip rob rod rot row rub rug rum run rut rye sac sad sag sap sat saw say sea set sew shy sin sip sir sit six ski sly sob sod son sop sot sow soy spa spy sty sub sue sum sun sup tab tad tag tan tap tar tax tea ten the thy tic tie tin tip tit toe ton too top tot tow toy try tub tug tun two urn use van vat vet vex via vie vim vow wad wag war was wax way web wed wet who why wig win wit woe wok won woo wow yak yam yap yaw yea yes yet yew you zap zed zen zip zoo able ache acid acre aged aide ally also arch area army aunt auto away axle back bait bake bald bale ball band bane bang bank bare bark barn base bass bath bead beak beam bean bear beat beef been beer bell belt bend best bias bike bile bill bind bird bite blow blue blur boar boat body bold bolt bomb bond bone book boom boot bore born boss both bout bowl bulk bull bump burn bury bush busy cafe cage cake calf call calm came camp cane cape card care cart case cash cast cave cell chat chef chin chip cite city clad clam clan clap claw clay clip clod clog club clue coal coat code coil coin cold colt comb come cone cook cool cope copy cord core cork corn cost cosy coup cove cozy crab crew crop crow cube cult curb cure curl cute dale damp dare dark darn dart dash data date dawn dead deaf deal dear deck deed deem deep deer defy deli deny desk dial dice diet dime dine dire dirt disc dish disk dock does dome done doom door dose dove down doze drab drag draw drew drip drop drum dual duck duct dude duel duet duke dull dumb dump dune dung dunk dupe dusk dust duty each earl earn ease east easy edge edit else emit envy epic even ever evil exam exit face fact fade fail fair fake fall fame fang fare farm fast fate fawn fear feat feed feel feet fell felt fend fern file fill film find fine fire firm fish fist five flag flaw flea fled flee flew flip flit foam foil fold folk fond font food fool foot ford fore fork form fort foul four fowl free frog from fuel full fume fund funk fury fuse fuss gait gale gall game gang gape gash gasp gate gave gaze gear gene germ gift gild gill gist give glad glee glen glib glob glom glow glue glut gnat gnaw goat goes gold golf gone good gore gory gown grab gray grew grid grim grin grip grit grow grub gulf gull gulp gush gust guts hack hail hair hale half hall halt hand hang hare hark harm harp hash hate haul have haze head heal heap hear heat heed heel held hell help herb herd here hero hide high hike hill hilt hind hint hire hold hole holy home hone hood hook hope horn hose host hour howl huff huge hull hump hung hunt hurl hurt husk hymn idea inch info into iron isle itch item jack jade jail jamb jape java jazz jeer jest jilt jive jobs jock join joke jolt jury just kale keen keep kelp kept kick kind king kite knee knew knit knob knot know lace lack lade lady laid lake lame lamp land lane lard lark lash lass last late lawn lead leaf leak lean leap left lend lens less lick lien lieu life lift like limb lime limp line link lion list live load loaf loam loan lock lode loft logo lone long look loom loop lore lorn lose loss lost loud love luck lull lump lung lure lurk lush lust mace made maid mail main make male mall mane many mare mark mash mask mass mast mate math maze mead meal mean meat meet meld melt memo mend menu mere mesh mess mild mile milk mill mime mind mine mint mire miss mist mite moan moat mock mode mold mole molt monk mood moon moor more morn moss most moth move much muck mule mull murk muse mush must mute myth nail name nape navy near neat neck need nest news next nice nick nine node none noon norm nose note noun nude null oath obey odds okay omen omit once only onto opal open opts oral orca over owed oxen pace pack pact page paid pail pain pair pale palm pane pang pare park part pass past path pave pawn peak peal pear peat peck peek peel peer pelt pend perk pest pick pier pike pile pine pink pint pipe pith plan play plea plod plot plow ploy plug plum plus pock poem poet poke pole poll polo pond pony pool pope pore pork port pose post pour pray prep prey prod prop puck pull pulp pump punk pure push race rack raft rage raid rail rain rake ramp rang rank rant rash rasp rate rave raze read real ream reap rear reed reef reel rein rely rend rent rest rice rich ride rift rill rime rind ring riot rise risk road roam roar robe rock rode role roll roof room root rope rose rosy rout rove ruin rule rump rung ruse rush rust sack safe sage said sail sake sale salt same sand sane sang sank sash save scan scar seal seam sear seat sect seed seek seem seen self sell send sent sept shed shin ship shop shot show shut sick side sift sigh sign silk sill silt sing sink site size skit slab slag slam slap slat slaw slay sled slew slid slim slit slob slop slot slow slug slum slur smog snap snag snip snob snot snow snub soak soap soar sock soil sold sole some song soon soot sore sort soul sour span spar spec sped spin spit spot spry spur stab stag star stay stem step stew stir stop stow stub stud stun such suit sulk sump sung sunk sure surf swan swap swat sway swim swum tack tact tail take tale talk tall tame tang tank tape taps tart task taxi teak teal team tear tell tend tent term test text than that them then thin this thud thus tick tide tidy tier tile till tilt time tine tiny tire toad toil told toll tomb tone took tool tops tore torn toss tour town trap tray tree trek trim trio trip trod trot true tube tuck tuft tuna tune turf turn tusk twin type ugly undo unit unto upon urge used user vain vale vane vary vase vast veil vein vent verb very vest veto vial vice view vine visa void volt vote wade wage wail wait wake walk wall wand want ward warm warn warp wart wary wash wave wavy waxy weak wean wear weed week well welt went were west what when whim whip whom wick wide wife wild will wilt wily wind wine wing wink wipe wire wise wish wisp with woke wolf womb wood wool word wore work worm worn wove wrap wren yarn yawn year yell yelp yoga yolk your zeal zero zest zinc zone zoom abate abbey abhor abide abort about above abuse abyss acute adapt admit adopt adult after again agent agile aging agree aided alarm album alert algae alibi alien align alike alive allay alley allot allow alloy aloft alone along aloof alpha altar amaze ample amuse angel anger angle angry ankle annex anvil apart apple apply apron arena argue arise armor aroma arose array arrow aside asset atlas attic audio audit avail await awake award aware awful axiom bacon badge badly baker baron basal basic basin basis batch beach beard beast began begin being below bench berry birth black blade blame blank blast blaze bleed blend bless blind blink bliss block blond blood bloom blown board boast bonus boost booth bound brace brain brand brass brave bread break breed brick bride brief bring brink broad broke broom brown brush buddy build built bunch burst buyer cabin cable camel candy cargo carry carve catch cater cause cease chain chair chalk champ chaos charm chart chase cheap check cheek cheer chess chest chick chief child chill china choir chord chose chunk churn civic claim clamp clash clasp class clean clear clerk cliff climb cling clock clone close cloth cloud clown coach coast color comet comic coral count court cover crack craft crane crash crawl crazy cream creed creek crest crime crisp cross crowd crown crude crush curve cycle daily dance debut decal decay decoy delta dense depot depth derby devil diary dirty disco ditch dodge doing donor doubt dough draft drain drake drama drank drape drawn dread dream dress dried drift drill drink drive drone drown drove drugs drunk dryer dying eager eagle early earth eight elder elect elite email ember empty endow enemy enjoy enter entry equal equip erase error essay evade event every exact exalt exile exist extra faint fairy faith false fault feast fiber field fifth fifty fight final first flame flash fleet flesh float flock flood floor flora flour fluid flush focus force forge forth forum found frame frank fraud fresh front frost froze fruit fully funny ghost giant given glade glare gleam glide globe gloom glory glove going grace grade grain grand grant grape grasp grass grave great greed green greet grief grill grind gripe groan groom gross group grove grown guard guess guest guide guild guilt guise gulch gully habit happy harsh haste haven heard heart heavy hence hobby honey honor horse hotel house human humor hurry ideal image imply incur index indie infer inner input inter intro issue ivory jewel joint joker judge juice jumbo juror kebab knack kneel knelt knife knock known label labor lance large laser latch later laugh layer leach learn lease leave legal lemon level lever light limit linen liver local lodge logic loose lover lower loyal lucky lunar lunch maker manor maple march marry match mayor media mercy merit metal meter might minor minus model money month moral motor mount mouse mouth moved movie music naive nerve never night noble noise north noted novel nurse nylon ocean offer often olive onset opera orbit order organ other ought outer owned oxide padre paint panel panic paper party paste patch pause peach pearl pedal penny phase phone photo piano piece pilot pitch pixel pizza place plain plane plant plate plaza plead pluck plumb plume plump point polar pound power press price pride prime print prior prize probe prone proof proud prove proxy psalm pupil purse queen quest quick quiet quite quota quote radar radio raise rally ranch range rapid ratio reach react ready realm rebel reign relax relay renew reply rider ridge rifle right rigid rival river robot rocky rouge rough round route royal rugby ruler rural sadly saint salad sauce scale scare scene scent scope score scout scrap sense seize serve setup seven shade shaft shake shall shame shape share shark sharp sheer sheet shelf shell shift shine shirt shock shoot shore short shout shown sight silly since sixth sixty sized skate skill skull slant slate slave sleep slice slide slope smart smell smile smoke snake solar solid solve sorry sound south space spare spark speak speed spend spent spike spine spite split spoke spoon sport spray squad stack staff stage stain stake stall stamp stand stare start state stays steal steam steel steep steer stern stick stiff still stock stole stone stood stool store storm story stove strap straw stray strip stuck study stuff style sugar suite sunny super surge swamp swear sweep sweet swept swift swing sword swore swung table taken taste taxes teach teeth tempo theft theme there thick thing think third those three threw throw thumb tiger tight timer tired title today token topic total touch tough tower toxic trace track trade trail train trait trash treat trend trial trick troop truck truly trump trunk trust truth tumor twice twist tying ultra uncle under unify union unite unity until upper upset urban usage usual utter valid value valve vault verse video vigor vinyl viral virus visit vital vivid vocal voice voter wagon waste watch water weary weave wedge weigh weird whale wheat wheel where which while white whole whose widen width wield woman woods world worry worse worst worth would wound wrath write wrote yield young yours youth"
