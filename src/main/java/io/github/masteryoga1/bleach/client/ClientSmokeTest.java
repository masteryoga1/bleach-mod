package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.StoveBlockEntity;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.closet.Extra;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.AcademyInstructor;
import io.github.masteryoga1.bleach.entity.Adjuchas;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.BlackSun;
import io.github.masteryoga1.bleach.entity.BluePillar;
import io.github.masteryoga1.bleach.entity.CajaNegacion;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.DeathTroupe;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.DragonSpirit;
import io.github.masteryoga1.bleach.entity.DutyShinigami;
import io.github.masteryoga1.bleach.entity.EspadaCreature;
import io.github.masteryoga1.bleach.entity.EspadaServant;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.Gillian;
import io.github.masteryoga1.bleach.entity.GintoCast;
import io.github.masteryoga1.bleach.entity.GrandFisher;
import io.github.masteryoga1.bleach.entity.GrandFisherLure;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.entity.HellButterfly;
import io.github.masteryoga1.bleach.entity.HellGate;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowMask;
import io.github.masteryoga1.bleach.entity.IceDragon;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.Konjiki;
import io.github.masteryoga1.bleach.entity.KorogiDome;
import io.github.masteryoga1.bleach.entity.Kototsu;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.entity.LetztPfeil;
import io.github.masteryoga1.bleach.entity.Lilynette;
import io.github.masteryoga1.bleach.entity.LongBlade;
import io.github.masteryoga1.bleach.entity.Myoo;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.PackWolf;
import io.github.masteryoga1.bleach.entity.PersonSpirit;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.QuincyElder;
import io.github.masteryoga1.bleach.entity.QuincyHunter;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.entity.Runuganga;
import io.github.masteryoga1.bleach.entity.RyumonAxe;
import io.github.masteryoga1.bleach.entity.SeeleSchneiderPfeil;
import io.github.masteryoga1.bleach.entity.Senkaimon;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import io.github.masteryoga1.bleach.entity.Shrieker;
import io.github.masteryoga1.bleach.entity.ShriekerLeech;
import io.github.masteryoga1.bleach.entity.Soldat;
import io.github.masteryoga1.bleach.entity.SonidoImage;
import io.github.masteryoga1.bleach.entity.SoulCopy;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.entity.Starrk;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.entity.Tenchuren;
import io.github.masteryoga1.bleach.entity.Tenshintai;
import io.github.masteryoga1.bleach.entity.Tesla;
import io.github.masteryoga1.bleach.entity.ThrownCrescent;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import io.github.masteryoga1.bleach.entity.TitereDoll;
import io.github.masteryoga1.bleach.entity.Togabito;
import io.github.masteryoga1.bleach.entity.TreasureFlower;
import io.github.masteryoga1.bleach.entity.TrialBlade;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.entity.UtsusemiImage;
import io.github.masteryoga1.bleach.entity.VastoLorde;
import io.github.masteryoga1.bleach.entity.WallPicture;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.ZabimaruLash;
import io.github.masteryoga1.bleach.entity.ZabimaruSpirit;
import io.github.masteryoga1.bleach.entity.ZangetsuSpirit;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.food.Dish;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.guide.FunThing;
import io.github.masteryoga1.bleach.guide.GuideRow;
import io.github.masteryoga1.bleach.item.ArrancarUniformItem;
import io.github.masteryoga1.bleach.item.SeeleSchneiderItem;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.quincy.BloodlineChoice;
import io.github.masteryoga1.bleach.quincy.BlutMode;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.quincy.GintoSpell;
import io.github.masteryoga1.bleach.quincy.QuincyKey;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Bracket;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.DangaiLogic;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.KidoHeal;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.MissionPage;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.QuincyRansotengai;
import io.github.masteryoga1.bleach.soul.ShareLogic;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.TournamentView;
import io.github.masteryoga1.bleach.soul.TravelLogic;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.VisoredMask;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.TrophyPage;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.DangaiPlan;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.GateState;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNoches;
import io.github.masteryoga1.bleach.world.MoonPhases;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import io.github.masteryoga1.bleach.world.RoyalKeeper;
import io.github.masteryoga1.bleach.world.Rukongai;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import io.github.masteryoga1.bleach.zanpakuto.JinzenScene;
import io.github.masteryoga1.bleach.zanpakuto.JinzenStep;
import io.github.masteryoga1.bleach.zanpakuto.JinzenStepKind;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * A check CI runs on a real client (the {@code runClientSmokeTest} Gradle task, which sets
 * {@code -Dbleach.smokeTest=true}). It makes a flat world, answers the bloodline question as a Human,
 * turns the player into a Plus, beside whom a summoned Shinigami on duty must be seen and must leave when
 * its time is up, releases reiatsu, brings on Encroachment, turns them into a Hollow and opens the soul
 * screen. Then it makes them a Shinigami in the Shihakushō with a sheathed Asauchi,
 * opens the Tailoring Table and the instructor's dialogue, flash steps, stands on reishi footing by
 * jumping while falling, summons each Hollow and a Plus, cracks a mask, purifies a
 * Hollow, sends a Plus on, opens a Garganta and checks that a soul just below the threshold sees only
 * a shimmer. Next, as a Shinigami again whose Asauchi bond is full, it sits in Jinzen through the real
 * sneak and use keys, takes the red ribbon, closes the screen, learns Zangetsu's name, releases it,
 * looses a Getsuga Tenshō and opens the soul screen. Last, it makes them an Echt Quincy in the white
 * garb, draws the Heilig Bogen through the real use key, fires a Heilig Pfeil into the sky and another
 * at a Hollow, calls Blut Vene, uses Hirenkyaku and opens the soul screen once more.
 *
 * <p>Then come the arts past the third tier. In the mastered Sanrei Glove a full draw looses its two
 * flank arrows; tearing the glove with two taps of the Quincy Form key begins Letzt Stil, whose long
 * draw fires a Letzt Pfeil. The power is sealed and restored by command, and Ginrei Kojaku streams
 * arrows while drawn, then calls down Licht Regen. A Seele Schneider forms in the main hand and is
 * fired from the offhand; Gintō cast Wolke underfoot and Heizen on a Hollow. Last, Vollständig gives
 * flight, Sklaverei is switched on and off, and Vollständig is let go in the air, so the landing must
 * not hurt. The soul screen is opened again.
 *
 * <p>Last comes the Quincy in the world. A Quincy Elder and a Quincy Hunter are summoned and must be
 * seen; talking to the Elder opens his dialogue, and taking his trial binds the player, who weaves
 * Ransōtengai with the Quincy Form key's sneak press to break free and so learns it. The Hunter's
 * dialogue opens too. In the Wandenreich uniform the player opens the Tailoring Table on its
 * second page. A Hollow Bait site is opened by command, its wave comes through a Garganta, and its
 * finale cracks the sky, through which a Gillian comes down; the sky closes again when the site is
 * stopped. Ransōtengai is woven once more and let go with the key, so the collapse follows, and the
 * soul screen is opened again.
 *
 * <p>Last of all the player becomes a Hollow while still in the Wandenreich uniform, which the hide
 * sheds into the inventory; Hollow sight comes on and the food bar is held full. Holding the real
 * Devour key on a summoned Plus opens the mask's jaw and devours it, and Sneak with the key turns the
 * sight off. It grows five parts of other Hollows by command, which must reach its look, and the soul screen is opened a
 * last time with the Body page behind it, and a look in first person, bare-handed, shows the
 * claws and the edge of the mask. Then a Gillian and an Adjuchas are summoned to stand still, the
 * Gillian's hit boxes must sit on its body, and a summoned Cero is drawn.
 *
 * <p>At the very end the player rises through the Menos forms by command. In a space cleared for it
 * the body grows to a Gillian's height; holding the real Cero key gathers a Cero at its mouth, and
 * letting it go past half fires it. Then the body shrinks at once to an Adjuchas and to a Vasto Lorde,
 * each drawn as its form.
 *
 * <p>Then the bare-handed Vasto Lorde becomes an Arrancar by command, seen from in front: a person's
 * size again, with the fragment of its mask, its hole and its own blade in hand. It wins the Sexta
 * Espada's seat, as Grimmjow's fall gives it, and its rank and its tattooed number must reach the client.
 * The soul screen is opened on it, and the real Release key calls out its Resurrección, which must draw the released
 * Vasto Lorde and raise its health; the Seal key seals it again, and the wait before the next release
 * must reach the client. Then, seen from behind, where its tattoo may be, the sealed Arrancar's Sonído,
 * through the real flash step request, must carry it further than a first Shunpo, and holding the real
 * Devour key still sends out Pesquisa, which must outline a Plus standing behind a stone wall. Seated
 * among the Espada and made strong enough to pay by command, the Arrancar sneaks and holds the real Cero
 * key, which gathers a Gran Rey Cero in its blade's colour that fires by itself and is paid for. Then it
 * is mounted by command on a summoned Negación light, which must lift it, and sneaking must leave the
 * light, falling slowly. Then it puts on the white Arrancar uniform by command, seen from in front.
 * Then, seen from behind, a Privaron Espada and a Número are summoned to stand still before it, and both
 * must reach the client dressed and armed, the bare-chested Privaron Espada with the 3 of its old seat
 * tattooed on it. A Caja Negación is summoned and the Número mounted in it by command: the cage must
 * close on it and then hide it from the player, and must let it out when the cage is killed. Then, in
 * first person, the player is mounted in a Caja of its own, which must hold it; sneaking must not get it
 * out, and when that cage is killed too it must let the player go, falling slowly. Then, a Shinigami
 * again by command, it faces its inner Hollow by command, which must come out beside it, and beats it by
 * command, after which the Hollow must be gone and the win must reach the client. Seen from in front, the
 * Visored puts its Hollow mask on by command, which must reach the client with its look, and in first
 * person, framed by the mask's edge, it must still be on; then the real Hollow Mask key takes it off, and
 * the client must see it gone and its wait begun. Last, seen from behind and looking up, the Visored learns
 * Zangetsu's name again and releases it, is given ten minutes of masks worn by command and puts the mask back
 * on by command, which must reach the client with the training. Holding the real Cero key must gather a Cero
 * at its face in the masked Visored's crimson, and letting it go past half must fire it four blocks wide; then
 * the Getsuga Tenshō it looses must reach the client as the black one. The soul screen is opened on the masked
 * Visored. Last, seen from in front, the Hollow is taken away and rooted again by command, and seizes the body by
 * command, which must reach the client as half a mask; in first person, framed by the left half of the mask's edge,
 * it must still hold the body, and then the real Hollow Mask key tears the half mask off, and the client must see it
 * gone and the weariness after it.
 *
 * <p>Finally, seen from behind, the Shinigami is given Kidō 10 by command, and the real Kidō key casts Hadō #1 Shō, the
 * spell a soul that never chose falls back on, at a summoned villager, which must be hurt, and the cast must train
 * Kidō. Sneaking with the key must choose #4 Byakurai, which must reach the client and which the action bar must name;
 * the key alone then casts it, whose white trace must reach the client in the colour of the client's own synced copy
 * of the spell, and it must train Kidō again. Sneaking with the key once more must choose #31 Shakkahō and print its
 * incantation in the chat. Its romaji, sent through the real chat as a player types it, must be spoken back to the
 * player, and the spell must not go off before the chant is said; then it must, its crimson trace must reach the
 * client, and the chanted cast must train Kidō twice over. Then #33 Sōkatsui's incantation in the mod's own English,
 * sent the same way, must cast it, whose blue trace must reach the client. Given Kidō 18 by command, sneaking with the
 * key twice must choose #58 Tenran, and the key alone must blow it at a fresh villager, which must be hurt, and its pale
 * trace must reach the client. Last, given Kidō 42, sneaking with the key must choose #63 Raikōhō, and holding the key
 * must gather its yellow orb at the palm, which must reach the client with no bolt before it; then the bolt must go off
 * by itself, the key still held, and its yellow trace reach the client. Then sneaking with the key must choose Bakudō #1
 * Sai, which comes after every Hadō, and the key alone must cast it at a fresh villager, whose pale gold trace must
 * reach the client and stop at the villager; and the same for #4 Hainawa and its yellow trace. Last, with a fresh
 * villager, sneaking with the key must choose #9 Geki and print its incantation in the chat; its romaji, sent through the
 * real chat, must be spoken back and must not cast it before the chant is said; then it must go off at the villager,
 * binding its arms and holding its body at once, and its red trace must reach the client and stop at it. The spell
 * chosen after Geki is #21 Sekienton, which the action bar must name and which has no incantation, and #61 Rikujōkōrō is
 * chanted all the same: its romaji must be spoken back and must not cast it before the chant is said, and its pale
 * yellow trace must reach the client and stop at the villager. The key alone raises Sekienton's red smoke, which must
 * quicken the player and not blind it; sneaking with the key chooses #39 Enkōsen, which the key raises before the
 * player: a blow of 4 from two blocks ahead must not land, and one from two blocks behind must. Sneaking with the key
 * twice more must choose #81 Dankū, which the action bar must name, and the key alone must raise its wall of light,
 * which must reach the client two blocks south of the player, facing it, 5 wide and 4 tall, and be gone 6 seconds
 * later. Sneaking with the key once more must choose Kaidō, which the action bar must name alone, and the key held must
 * heal a hurt villager two blocks south of the player, which must reach the client whole within three seconds, and
 * then, with no one in reach and natural regeneration off, the player's own wounds, by a heart a second; then the soul
 * screen's Kidō button must open the Kidō page with all 14 spells and Kaidō chosen, a click on Sōkatsui's row must
 * choose it on the server, which the action bar and chat must show, and the page's Back button must go back to the
 * soul screen. Last, handed a Jigokuchō, holding the Gate key must turn the blade, which the action bar must say, and
 * open a Senkaimon that reaches the client two blocks south of the player, facing it, 3 wide and 4 tall. Standing in it
 * must bring the player to the Senkaimon court in Seireitei at exactly y 72. A tp onto Seireitei's lawn must stand it
 * where the south wall reaches the client in Sekkiseki to its top beside the gate's 16-block gap. A tp must then stand
 * it two blocks inside the Academy's gate in Seireitei, where the Academy and its instructor must reach the client,
 * and another must stand it on the lawn again. Once the first gate's wait has run, a gate opened in Soul Society must
 * bring the player home. Then, its Jigokuchō taken, a third gate must take it into the Dangai, set on a lane's floor
 * between its walls of Kōryū, which the action bar must say, with the lane's Kōtotsu waiting at its start; it looks
 * back at the Kōtotsu, then, moved near the lane's end, it walks out and must come out over the Rukongai, falling
 * slowly. Last, as a soul that has passed on, it is killed, and a new player must wake at a Rukongai home drawn for it,
 * at least 32 blocks from where it died, with the district named on the action bar, and Hueco Mundo's five blocks, set
 * down before it, must reach the client. Made an Arrancar by command on Seireitei's plateau, it holds the Gate key: the
 * action bar must say the air is torn at, and a Garganta of a person's size must open 1.8 blocks ahead, level with its
 * feet. Moved into it, it must come out on white sand on Las Noches' level ground in Hueco Mundo at exactly y 96, under
 * a black sky with the moon full overhead where the Overworld's is new. Moved into Las Noches' court, once the dome's
 * lining, the court's tiles and their light reach the client, the frame's centre must turn the sky's blue and the floor's
 * light white; it looks up at the lit ceiling and goes back to the level ground. There, in creative, the key must tear a
 * second Garganta open the same way, and moved into it in survival, the soul must come out in the Overworld on the block
 * it last left the Overworld from by a gate, the third. There a Shrieker, summoned standing still in the air before it,
 * must reach the client unhidden, the soul looks at it for a shot that shows its bar as well, and it must be gone once
 * killed by command. A second, set on the soul from the server, must loose its leeches, which must cling at the soul's
 * back on its client, and then ring its tongue there, the soul looking at it for a shot of the tongue; killed before the
 * ring is out, it and its leeches must be gone. A Shinigami again by command, the soul cuts down a third with its own
 * Getsuga Tenshō on the server: the Gate of Hell must rise unhidden behind it, its body held whole and upright, the soul
 * looks at the Gate for a shot as the body is drawn in along its blade, credited once with no soul rising, and the body
 * must be gone before the run quits. Then, bound to Zangetsu again with its Bankai granted, the soul calls Tensa
 * Zangetsu, seen from the front: the blade in hand must reach the client in Bankai in its own model, with the soul
 * quickened and its coat drawn on it; its Getsuga Tenshō must be the black one with no mask on; and the seal key must
 * step it all back down to Shikai, the coat no longer drawn, after which the Bankai is revoked and the blade put away.
 * Last, bound to Zabimaru with its Bankai granted, the soul calls Hihiō Zabimaru, seen from behind: the blade must reach
 * the client in Bankai in its own model, with the serpent's reach on the soul and its pelt drawn on it; a far blow at an
 * iron golem hung before it must bring out the serpent, drawn in bone; Hikotsu Taihō must go from its jaws as a beam
 * in Zabimaru's red; and the seal key must seal it all, the pelt no longer drawn, after which the Bankai is revoked,
 * the blade put away and the golem killed.
 *
 * <p>Nearly all of it is seen with the camera behind the player, so the chain, mask, garb, saya,
 * NPCs, Hollows, zanpakutō, bow, arrows, veins, glove, wings, blades, casts, uniform, threads, rifts,
 * Hollow body, Menos, Cero, Arrancar, Arrancar NPCs, Negación light, Caja Negación, inner Hollow, Visored
 * mask, masked Cero, black Getsuga Tenshō, half mask, Kidō traces, orb, smoke, shield and wall, the Senkaimon, the
 * Seireiheki, the Dangai's lane, Kōryū and Kōtotsu, Hueco Mundo's blocks, dunes and moon, Las Noches' sky, the Shrieker,
 * its leeches in flight and HUD are drawn, and screenshots of the main moments are saved for review. Any crash in the
 * mod's client code fails the run, and so does anything that did not reach the client as expected.
 */
public final class ClientSmokeTest {
    public static final String PASSED = "Bleach client smoke test passed";
    private static final String FAILED = "Bleach client smoke test FAILED: ";
    /** Give up if the world has not loaded after this many client ticks (five minutes). */
    private static final int WORLD_TIMEOUT_TICKS = 6000;

    /** How far the flash step must carry the player, and how high above the ground footing must hold them. */
    private static final double DASH_MIN_DISTANCE = 4.0;
    private static final double FOOTING_MIN_HEIGHT = 8.0;
    /** How far the Arrancar's Sonído must carry the player: further than a first Shunpo goes. */
    private static final double SONIDO_MIN_DISTANCE = 8.0;
    /** What the page of one's own Hollow is given to make. */
    private static final BowDesign OWN_BOW = BowDesign.PLAIN.with(BowDesign.Shape.WING).with(BowDesign.Charm.CROSS).with(BowDesign.Arrow.STAR).in(0xE8EDF4, 0xFF6AB0, 0xFFD24A);
    private static final FullbringDesign OWN_FULLBRING = FullbringDesign.PLAIN.with(FullbringDesign.Form.GUITAR).with(FullbringDesign.Boots.WINGED).in(0xC8202E, 0xFFD24A, 0x7FE4FF);
    private static final HollowDesign OWN_HOLLOW = HollowDesign.PLAIN.with(HollowDesign.Mask.DRAGON).with(HollowDesign.Horns.DEER).with(HollowDesign.Marks.FLAMES)
            .with(HollowDesign.Hide.SCALES).with(HollowDesign.Back.WINGS);
    /** The masks' time worn that {@code bleach visored @s train 600} gives: ten minutes, the masked Cero's gate. */
    private static final long VISORED_TRAINED_TICKS = 12_000L;
    /** How high the Negación light must lift the player before it is left. */
    private static final double NEGACION_MIN_RISE = 2.0;
    /** How far around the player the summoned Hollows and Plus, and the Garganta, are looked for. */
    private static final double SUMMONED_RANGE = 24.0;
    private static final double RIFT_RANGE = 40.0;
    /** Where the player stands in Soul Society: Seireitei's lawn, 40 blocks inside the south wall, east of its gate. */
    private static final double SOUL_SOCIETY_X = 16.5, SOUL_SOCIETY_Z = SeireiteiPlan.SEIREITEI_RADIUS - 39.5;
    /** The tp that stands the player there, at y 72 for any seed, facing the south wall 40 blocks off. */
    private static final String LAWN_TP = String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 -20", SOUL_SOCIETY_X,
            SeireiteiPlan.PLATEAU_Y, SOUL_SOCIETY_Z);
    /** Where the tp sets the player in its Dangai lane: 1.5 blocks short of the lane's end. */
    private static final double LANE_END_Z = DangaiPlan.EXIT_Z - 1.5;
    /** Where the player stands in Hueco Mundo: on Las Noches' level ground, 4.5 blocks inside its edge, due south. */
    private static final double HUECO_MUNDO_X = 0.5, HUECO_MUNDO_Z = HuecoMundoPlan.LEVEL_RADIUS - 4.5;
    /** Where the player stands in Las Noches' court, on the tiles south-east of the fifth tower's foot. */
    private static final Vec3 COURT = new Vec3(12.5, HuecoMundoPlan.LEVEL_Y, 12.5);
    /** The dome's lining due west of the court, 70 blocks off and past the fog's end, and the court's tiles underfoot. */
    private static final BlockPos COURT_LINING = new BlockPos(-58, 97, 12), COURT_FLOOR = new BlockPos(12, 95, 12);
    /** The halls' floor at its dimmest: the lightmap's cell for this block light and no sky light. */
    private static final int LIT_BLOCK = 7;
    /** The lightmap's texture, as vanilla names the one its renderer registers. */
    private static final ResourceLocation LIGHT_MAP = ResourceLocation.withDefaultNamespace("dynamic/light_map_1");
    /** How long the sky beat may hold the clock at one of its steps before the run fails: 30 seconds. */
    private static final int SKY_WAIT_TICKS = 600;
    /** How far south of an Arrancar its Garganta stands, and how far back it steps to see the whole tear. */
    private static final double RIFT_AHEAD = 0.3 + 1.0 + GargantaRift.PASSAGE_GAP, RIFT_STEP_BACK = 6.0;
    /** Where on Seireitei's plateau the Arrancar tears its Garganta: its tear stands over Hueco Mundo's arrival spot. */
    private static final double TEAR_FROM_Z = HUECO_MUNDO_Z - RIFT_AHEAD;
    /** Summoned creatures stand still, facing south, towards a player who faces north. */
    private static final String STILL = "{NoAI:1b,Rotation:[0f,0f]}";
    /** A splash bottle of water, falling, for {@code /summon minecraft:potion}. */
    private static final String WATER_BOTTLE = "{Item:{id:\"minecraft:splash_potion\",count:1,components:"
            + "{\"minecraft:potion_contents\":{potion:\"minecraft:water\"}}},Motion:[0.0,-0.5,0.0]}";
    /** The first tick of Grand Fisher's beat; its steps and checks count from here. */
    private static final int GRAND_FISHER_AT = 9180;
    /**
     * A still, bare-chested Privaron Espada facing the player: seat 103, so the 3 of its old seat on its chest (this
     * UUID's spot is CHEST_LEFT), its hole at the sternum, a Halcón blade and the second mask remnant.
     */
    private static final String PRIVARON_NPC = "{NoAI:1b,Rotation:[180f,0f],UUID:[I;0,1,0,0],Rank:{seat:103},"
            + "ArmorItems:[{id:\"bleach:arrancar_zori\",count:1},{id:\"bleach:arrancar_hakama\",count:1},{},{}]}";
    /** A still Número 34 facing the player, in the whole uniform. */
    private static final String NUMERO_NPC = "{NoAI:1b,Rotation:[180f,0f],Rank:{numero:34},"
            + "ArmorItems:[{id:\"bleach:arrancar_zori\",count:1},{id:\"bleach:arrancar_hakama\",count:1},"
            + "{id:\"bleach:arrancar_jacket\",count:1},{}]}";
    /** How many ticks the bloodline question stays open before it is answered, so a screenshot shows it. */
    private static final int BLOODLINE_ANSWER_TICKS = 5;
    /** The first step, which turns the player into a Plus and so takes the bloodline question away. */
    private static final int FIRST_STEP_TICK = 40;
    /** How long the steps wait on the bloodline answer before the run fails. */
    private static final int BLOODLINE_WAIT_TICKS = 400;
    /** The last ticks of the Senkaimon's arrival check and of the lawn's wall check, which a slow server can make late. */
    private static final int COURT_BY_TICK = 6800, WALL_BY_TICK = 6985;
    /** The press of the gate home, which waits for the first gate's wait to have run on a server that lost ticks. */
    private static final int GATE_HOME_PRESS_TICK = 7320;
    /** The step into the Garganta in Seireitei, which waits for the server's tear to have seen who stood in it. */
    private static final int GARGANTA_STEP_IN_TICK = 8475;
    /** How long the clock may wait in all, over every tick {@link #waitsForServer} holds, before the checks fail. */
    private static final int SERVER_WAIT_TICKS = 400;
    /** How many of the server's last chat lines are kept for the checks that read them. */
    private static final int CHAT_LINES_KEPT = 16;
    /** How many of the server's last action bar lines are kept for a failure to name. */
    private static final int ACTION_BAR_LINES_KEPT = 6;
    /** How long after a Shrieker is first seen to ring its shot is taken, so a frame drawn since shows the tongue. */
    private static final int RING_SHOT_TICKS = 5;
    /** The first tick of the Gate of Hell's beat, after Grand Fisher's; its steps and checks count from here. */
    private static final int HELL_GATE_AT = GRAND_FISHER_AT + 115;
    /** The first tick of Grand Fisher's ambush's beat, after the Gate of Hell's; its steps and checks count from here. */
    private static final int GRAND_FISHER_AMBUSH_AT = HELL_GATE_AT + 120;
    /** The first tick of Tensa Zangetsu's beat, after Grand Fisher's ambush's; its steps and checks count from here. */
    private static final int BANKAI_AT = GRAND_FISHER_AMBUSH_AT + 115;
    /** Tensa Zangetsu's model number, as Zangetsu's file gives its Bankai, and Zangetsu's in Shikai. */
    private static final int TENSA_MODEL = 4, SHIKAI_MODEL = 1;
    /**
     * The first tick of Hihiō Zabimaru's beat, 30 ticks after Tensa Zangetsu's ends, so that its first release falls well
     * past the 40-tick settle that Tensa Zangetsu's seal at {@code BANKAI_AT + 100} began. Its steps and checks count
     * from here.
     */
    private static final int HIHIO_AT = BANKAI_AT + 150;
    /** Hihiō Zabimaru's model number, as Zabimaru's file gives its Bankai, and sealed Zabimaru's. */
    private static final int HIHIO_MODEL = 5, ZABIMARU_SEALED_MODEL = 2;
    /**
     * The first tick of the materialised spirits' beat, as Hihiō Zabimaru's ends, 15 ticks after its seal; no step
     * here releases Bankai, so the settle does not apply.
     * Its steps and checks count from here.
     */
    private static final int SPIRITS_AT = HIHIO_AT + 120;
    /** How many times a spirit's body had been drawn as it came out. */
    private static int spiritsDrawn;
    /** The Bankai trial's beat, as the spirits' ends; half its 40 blades are enough to see. */
    private static final int BLADES_AT = SPIRITS_AT + 120, LEAST_BLADES = 20;
    /** How many times a trial's blade had been drawn as the trial began. */
    private static int bladesDrawn;
    /** The Tenshintai's beat, as the trial's ends. */
    private static final int TENSHINTAI_AT = BLADES_AT + 120;
    /** How many times a Tenshintai had been drawn as its beat began. */
    private static int dollsDrawn;
    /** The grown parts the Hollow player shows, one for each place on the body. */
    private static final List<HollowMutation> BODY_PARTS = List.of(HollowMutation.FEELERS, HollowMutation.WINGS,
            HollowMutation.FISTS, HollowMutation.SPIDER_LEGS, HollowMutation.VENOM_TAIL);
    /** A Vasto Lorde's beat, as the Tenshintai's ends. */
    private static final int VASTO_LORDE_AT = TENSHINTAI_AT + 120;
    /** Runuganga's beat, as the Vasto Lorde's ends. */
    private static final int RUNUGANGA_AT = VASTO_LORDE_AT + 120;
    /**
     * The line-up's beat, as Runuganga's ends: the named Espada summoned still before the soul, seen sealed, then put in
     * their forms and looks on the server and seen so; Grimmjow's arts have their own.
     */
    private static final int LINE_UP_AT = RUNUGANGA_AT + 120;
    /** How long a beat of the table has; when each named Espada's begins after the line-up's, and the end. */
    private static final int WINDOW_TICKS = 120, GLOTONERIA_AT = LINE_UP_AT + WINDOW_TICKS,
            LABORATORY_AT = GLOTONERIA_AT + WINDOW_TICKS, ZOMMARI_AT = LABORATORY_AT + WINDOW_TICKS,
            NNOITRA_AT = ZOMMARI_AT + WINDOW_TICKS, ULQUIORRA_AT = NNOITRA_AT + WINDOW_TICKS,
            YAMMY_AT = ULQUIORRA_AT + WINDOW_TICKS, HARRIBEL_AT = YAMMY_AT + WINDOW_TICKS,
            BARAGGAN_AT = HARRIBEL_AT + WINDOW_TICKS, STARRK_AT = BARAGGAN_AT + WINDOW_TICKS,
            PETALS_AT = STARRK_AT + WINDOW_TICKS, KAGEYOSHI_AT = PETALS_AT + WINDOW_TICKS * 3 / 4,
            HYORINMARU_AT = KAGEYOSHI_AT + WINDOW_TICKS / 2, SHIRAYUKI_AT = HYORINMARU_AT + WINDOW_TICKS / 2,
            KAMISHINI_AT = SHIRAYUKI_AT + WINDOW_TICKS * 3 / 4, KONJIKI_AT = KAMISHINI_AT + 70, ZANKA_AT = KONJIKI_AT + 60,
            KOJO_AT = ZANKA_AT + 60, PLAY_AT = KOJO_AT + 60, DRAGON_AT = PLAY_AT + 60,
            GIANT_AT = DRAGON_AT + 60, DOME_AT = GIANT_AT + 60,
            FLOWER_AT = DOME_AT + 60,
            TROUPE_AT = FLOWER_AT + 60,
            FISTS_AT = TROUPE_AT + 60,
            OWN_AT = FISTS_AT + 60,
            GOTEI_AT = OWN_AT + 60,
            OFFICER_AT = GOTEI_AT + 15, BADGE_AT = OFFICER_AT + 45,
            HAORI_AT = BADGE_AT + 30, COMMANDER_AT = HAORI_AT + 35, WITNESSES_AT = COMMANDER_AT + 25,
            BODY_AT = WITNESSES_AT + 25, FULLBRING_AT = BODY_AT + 30, ADVANCED_AT = FULLBRING_AT + 30,
            SENKA_AT = ADVANCED_AT + 35, SHUNKO_AT = SENKA_AT + 45, MASKS_AT = SHUNKO_AT + 45,
            HALF_MASK_AT = MASKS_AT + 60, WHOLE_AT = HALF_MASK_AT + 20, HELL_AT = WHOLE_AT + 34, WAR_AT = HELL_AT + 240,
            KNIGHTS_AT = WAR_AT + 40, SHADOW_AT = KNIGHTS_AT + 40, PALACE_AT = SHADOW_AT + 170,
            WAHRWELT_AT = PALACE_AT + 340, RUN_ENDS_AT = WAHRWELT_AT + 90;
    /** Sealed Senbonzakura's model, its bare hilt's the next; sealed Hyōrinmaru's, Shirayuki's, Shinsō's, Ashisogi Jizō's, Ryūjin Jakka's; Konjiki's; Kazeshini's; Katen Kyōkotsu's; the last. */
    private static final int SENBONZAKURA = 6, HYORINMARU = 8, SHIRAYUKI = 10, SHINSO = 23, ASHISOGI = 28,
            RYUJIN = 30, KONJIKI = 32, ZANKA = 33, KAZESHINI = 34, KATEN = 39, HOZUKIMARU = 42, TENKEN = 46, SUZUMUSHI = 49, SAKANADE = 52, KINSHARA = 55, TACHIKAZE = 58, LAST_BLADE = 60;
    /** Where Grimmjow's arts stand the soul: 8 blocks north of where the line-up began, behind its bodies. */
    private static final int ARTS_STAND_Z = -8;
    /**
     * A body a beat summons still: of this type, at this place about the soul as it began (x east, z south), facing this
     * way (0 south); seen sealed in his look, then in this form, of this size, and with this done to him on the server,
     * drawn with these parts shown and his blade in his hand in the form {@code held}, or his hand empty for -1; and what
     * he held as he was first seen, told likewise.
     */
    private record Sitter(Supplier<? extends EntityType<? extends NamedEspada>> type, double x, double z, float yaw,
                          byte form, EntityDimensions size, Consumer<NamedEspada> act, int shown, byte held,
                          Predicate<NamedEspada> look, byte first) {
        /** One first seen with his sealed blade in his hand, as all are but one who draws it late or never. */
        Sitter(Supplier<? extends EntityType<? extends NamedEspada>> type, double x, double z, float yaw, byte form,
               EntityDimensions size, Consumer<NamedEspada> act, int shown, byte held, Predicate<NamedEspada> look) {
            this(type, x, z, yaw, form, size, act, shown, held, look, NamedEspada.SEALED);
        }
    }
    /**
     * A beat's row of the spacing and fill table: its name and first tick, the air it clears about the soul's block as
     * {@code /fill ~x ~y ~z} takes it, the least spacing of its bodies across the ground, where the soul stands (its start
     * first) and looks once all are seen, about where it began, and its bodies; {@link #tableProblems} holds it so.
     */
    private record Window(String name, int at, BoundingBox fill, double spacing, List<Vec3> stands, Vec3 look,
                          List<Sitter> sitters) {
    }
    /** Grimmjow's look sealed, as his class alone gives it the client (his hole, his 6's spot) and the server sends it. */
    private static final Predicate<NamedEspada> GRIMMJOW_SEALED = body -> body.tattooNumber() == 6 && body.holePlace() == 2
            && body.tattooSpot() == ArrancarRank.Spot.LOWER_BACK_RIGHT && dressed(body, 1);
    /** Aaroniero's likewise: his mask on, his hole and his 9 hidden, and Glotonería his blade. */
    private static final Predicate<NamedEspada> AARONIERO_MASKED = body -> body instanceof Aaroniero his
            && his.head() == Aaroniero.MASK && body.holePlace() < 0 && body.tattooSpot() == null && dressed(body, 2);
    /** A man's size, every named Espada's but released Aaroniero's, Szayelaporro's and Zommari's, and Nnoitra's in scale. */
    private static final EntityDimensions MAN = EntityDimensions.scalable(0.6F, 1.8F);
    /** Grimmjow facing the soul, released, his 11 parts shown and Pantera not; and one turned away, left sealed. */
    private static final Sitter GRIMMJOW_FACING = new Sitter(ModEntities.GRIMMJOW, -1.0, -4.0, 0.0F, NamedEspada.RELEASED,
            MAN, body -> { }, 11, (byte) -1, GRIMMJOW_SEALED), GRIMMJOW_AWAY = new Sitter(ModEntities.GRIMMJOW,
            1.0, -4.0, 180.0F, NamedEspada.SEALED, MAN, body -> { }, 0, NamedEspada.SEALED, GRIMMJOW_SEALED);
    /**
     * Aaroniero at each end of the row, turned to the soul and masked until one shows the dead lieutenant's face, its hair
     * the one part more, and the other his capsule and his bared hand: only a head that reached the client is drawn so.
     * The first is given Nejibana to hold for the shot, which nothing here checks.
     */
    private static final Sitter AARONIERO_FACE = new Sitter(ModEntities.AARONIERO, -3.0, -4.0, -35.0F, NamedEspada.SEALED,
            MAN, body -> {
                ((Aaroniero) body).setHead(Aaroniero.FACE);
                ((Aaroniero) body).wield(true);
            }, 1, NamedEspada.SEALED, AARONIERO_MASKED),
            AARONIERO_CAPSULE = new Sitter(ModEntities.AARONIERO, 3.0, -4.0, 35.0F, NamedEspada.SEALED,
            MAN, body -> ((Aaroniero) body).setHead(Aaroniero.CAPSULE), 2, NamedEspada.SEALED, AARONIERO_MASKED);
    /** Glotonería facing the soul, his capsule, his bared hand and the mass shown: so all of him that moves is drawn. */
    private static final Sitter AARONIERO_GREAT = new Sitter(ModEntities.AARONIERO, 0.0, -7.0, 0.0F, NamedEspada.RELEASED,
            EntityDimensions.scalable(2.4F, 4.0F), body -> ((Aaroniero) body).setHead(Aaroniero.CAPSULE), 3,
            NamedEspada.RELEASED, AARONIERO_MASKED);
    /**
     * The line-up, in air 15 wide, 7 high and 10 deep before the soul: the two Grimmjows between the two Aaronieros, the
     * soul looking at the row's middle (at half their 1.8 height) for its shot, so that both ends, 37 degrees off, are in
     * view, then standing behind them for Grimmjow's arts, which go south between the ends.
     */
    private static final Window LINE_UP = new Window("line_up", LINE_UP_AT, new BoundingBox(-7, 0, -10, 7, 6, -1), 2.0,
            List.of(Vec3.ZERO, new Vec3(0.0, 0.0, ARTS_STAND_Z)), new Vec3(0.0, 1.8F * 0.5, -4.0),
            List.of(GRIMMJOW_FACING, GRIMMJOW_AWAY, AARONIERO_FACE, AARONIERO_CAPSULE));
    /**
     * Glotonería's row, from where Grimmjow's arts left the soul: him alone, 7 blocks off so that the whole of him is in
     * view, past his release's push, in air 11 wide, 8 high and 11 deep; the soul looks at his middle.
     */
    private static final Window GLOTONERIA = new Window("glotoneria", GLOTONERIA_AT, new BoundingBox(-5, 0, -11, 5, 7, -1),
            2.0, List.of(Vec3.ZERO), new Vec3(0.0, 2.0, -7.0), List.of(AARONIERO_GREAT));
    /** Szayelaporro's look sealed, as theirs: no mark drawn on him, and Fornicarás his blade. */
    private static final Predicate<NamedEspada> SZAYELAPORRO_SEALED = body -> body.holePlace() < 0
            && body.tattooSpot() == null && dressed(body, 4);
    /**
     * Szayelaporro's row, where Glotonería's stood: him sealed, his engine and his two, no sitters, set about him once he
     * is seen; and him released, past his release's push, his skirt, his two hands' fingers and his four wings shown, one of
     * them drawn back, with a copy of the soul itself and a doll of it beside him, no sitters either.
     */
    private static final Window LABORATORY = new Window("szayelaporro", LABORATORY_AT, new BoundingBox(-5, 0, -9, 5, 6, -1),
            2.0, List.of(Vec3.ZERO), new Vec3(0.0, 1.0, -5.0), List.of(new Sitter(ModEntities.SZAYELAPORRO, -1.5, -5.0,
            0.0F, NamedEspada.SEALED, MAN, ClientSmokeTest::furnish, 0, NamedEspada.SEALED, SZAYELAPORRO_SEALED),
            new Sitter(ModEntities.SZAYELAPORRO, 3.0, -6.0, 0.0F, NamedEspada.RELEASED, EntityDimensions.scalable(0.8F, 2.2F),
            ClientSmokeTest::copySoul, 7, (byte) -1, SZAYELAPORRO_SEALED)));
    /** Zommari's look sealed, as theirs: no mark drawn on him, and Brujería his blade. */
    private static final Predicate<NamedEspada> ZOMMARI_SEALED = body -> body.holePlace() < 0
            && body.tattooSpot() == null && dressed(body, 5);
    /**
     * Zommari's row, where Szayelaporro's stood: him sealed and, once he is seen, an image of him at his left, no sitter,
     * its time longer than he has yet to live, so that only his death ends it; and him released, past his release's push,
     * his hood, collar, bulb, seven great eyes and his brow's shown, those open on no one, his hands maybe folded still.
     */
    private static final Window ZOMMARI = new Window("zommari", ZOMMARI_AT, new BoundingBox(-5, 0, -9, 5, 6, -1), 2.0,
            List.of(Vec3.ZERO), new Vec3(0.0, 1.0, -5.0), List.of(new Sitter(ModEntities.ZOMMARI, -2.0, -5.0, 0.0F,
            NamedEspada.SEALED, MAN, body -> SonidoImage.leave(body, body.position().add(1.5, 0.0, 0.0), 0.0F, WINDOW_TICKS),
            0, NamedEspada.SEALED, ZOMMARI_SEALED), new Sitter(ModEntities.ZOMMARI, 3.0, -6.5, 0.0F, NamedEspada.RELEASED,
            EntityDimensions.scalable(1.8F, 3.5F), body -> {
                ((Zommari) body).embrion(Zommari.SPENT);
                ((Zommari) body).open(8);
            }, 12, (byte) -1, ZOMMARI_SEALED)));
    /** Nnoitra's look sealed, as theirs: no mark drawn on him, and Santa Teresa his blade. */
    private static final Predicate<NamedEspada> NNOITRA_SEALED = body -> body.holePlace() < 0
            && body.tattooSpot() == null && dressed(body, 6);
    /**
     * Nnoitra's row, where Zommari's stood: him sealed, at his size, then winding up to his sweep, his blade's arm up;
     * another behind at the west, his hand empty, his blade thrown east past the first's back, out 44 ticks, past the shot;
     * and one released at the east, clear of its way and past his release's push, at his released size, his other face, his
     * two horns and five of his six arms shown, all raised for his scythes, 2 blocks about him: clear of Tesla, in view.
     * Another Tesla stands released before the one behind: his arms reach 29 to 47 degrees off the middle of a view of 51.
     */
    private static final Window NNOITRA = new Window("nnoitra", NNOITRA_AT, new BoundingBox(-5, 0, -9, 11, 6, -1), 2.0,
            List.of(Vec3.ZERO), new Vec3(0.0, 1.0, -5.0), List.of(new Sitter(ModEntities.NNOITRA, 0.0, -5.0, 0.0F,
            NamedEspada.SEALED, MAN.scale(Nnoitra.SIZE), ClientSmokeTest::attend, 0,
            NamedEspada.SEALED, NNOITRA_SEALED), new Sitter(ModEntities.NNOITRA, -4.0, -8.0, -90.0F, NamedEspada.SEALED,
            MAN.scale(Nnoitra.SIZE), ClientSmokeTest::hurl, 0, (byte) -1,
            NNOITRA_SEALED), new Sitter(ModEntities.NNOITRA, 4.5, -6.0, 0.0F, NamedEspada.RELEASED,
            MAN.scale(Nnoitra.RELEASED_SIZE), body -> {
                ((Nnoitra) body).setWinds(Nnoitra.SCYTHES);
                ((Nnoitra) body).setArms(Nnoitra.SIX | 1 << Nnoitra.Arm.UPPER_RIGHT.ordinal());
            }, 8, (byte) -1, NNOITRA_SEALED)));
    /** Ulquiorra's look sealed, as theirs: his hole at his throat, his 4 hidden, and Murciélago his blade, drawn or not. */
    private static final Predicate<NamedEspada> ULQUIORRA_SEALED = body -> body.holePlace() == 0
            && body.tattooSpot() == null && dressed(body, 7);
    /**
     * Ulquiorra's row, where Nnoitra's stood: him sealed and unhurt, so that no blade is drawn in his hand first or last,
     * his free hand up; and him released, past his release's push, his face's black lines, the helmet's other half, his
     * hair's fall, his robe's halves, his wings and his lance shown; and across from that one him released twice, those
     * lines, that fall and his wings kept and his two horns, his collar of fur, his four limbs' and his tail shown, and his
     * spear, growing between his raised arms: still, he has no goal that would lay its ring or throw it. Its air is as wide
     * as the line-up's: open, wings of 2.2 to a side have their tips 44 degrees off the middle of a view of 51.
     */
    private static final Window ULQUIORRA = new Window("ulquiorra", ULQUIORRA_AT, new BoundingBox(-7, 0, -9, 7, 6, -1), 2.0,
            List.of(Vec3.ZERO), new Vec3(0.0, 1.0, -5.0), List.of(new Sitter(ModEntities.ULQUIORRA, 0.0, -5.0, 0.0F,
            NamedEspada.SEALED, MAN, body -> ((Ulquiorra) body).setWinds(Ulquiorra.HAND), 0, (byte) -1, ULQUIORRA_SEALED,
            (byte) -1), new Sitter(ModEntities.ULQUIORRA, 4.0, -6.5, 0.0F, NamedEspada.RELEASED, MAN,
            body -> ((Ulquiorra) body).setWinds(Ulquiorra.HANG), 8, (byte) -1, ULQUIORRA_SEALED, (byte) -1),
            new Sitter(ModEntities.ULQUIORRA, -4.0, -6.5, 0.0F, NamedEspada.SECOND, MAN,
            body -> ((Ulquiorra) body).setWinds(Ulquiorra.LANCE), 12, (byte) -1, ULQUIORRA_SEALED, (byte) -1)));
    /** Yammy's look sealed, as theirs: his hole in his chest, his 10 on his shoulder, and Ira his blade, never seen held. */
    private static final Predicate<NamedEspada> YAMMY_SEALED = body -> body.tattooNumber() == 10 && body.holePlace() == 1
            && body.tattooSpot() == ArrancarRank.Spot.SHOULDER_LEFT && dressed(body, 0);
    /**
     * Yammy's row: him sealed, his hands empty, bent over his fist; one on his back; and one released, far enough behind
     * them that all 8 blocks of him are in view and turned so that his left side is, his low body, its sixteen legs, his
     * other face and what grows on his head, back and arms shown, bent over his own fist, its ring before him and past his
     * box, where the client must have its part too ({@link #fistPlaced}). His tail's end lies just past the air behind.
     * East of him one in his last rage, 10 blocks tall, bent over both his hands: his legs two, his low body not drawn.
     */
    private static final Window YAMMY = new Window("yammy", YAMMY_AT, new BoundingBox(-9, 0, -20, 9, 11, -1), 2.0,
            List.of(Vec3.ZERO), new Vec3(0.0, 2.0, -4.0), List.of(new Sitter(ModEntities.YAMMY, 0.0, -4.0, 45.0F,
            NamedEspada.SEALED, MAN.scale(Yammy.SIZE), body -> ((Yammy) body).setAct(Yammy.DRIVEN,
            body.position().add(-1.6, 0.0, 1.6)), 1, (byte) -1, YAMMY_SEALED, (byte) -1), new Sitter(ModEntities.YAMMY,
            3.5, -5.0, 90.0F, NamedEspada.SEALED, Yammy.LYING.scale(Yammy.SIZE),
            body -> ((Yammy) body).setAct(Yammy.DOWN, null), 2, (byte) -1, YAMMY_SEALED, (byte) -1), new Sitter(
            ModEntities.YAMMY, -4.5, -13.0, 45.0F, NamedEspada.RELEASED, Yammy.IRA.scale(Yammy.IRA_SIZE),
            body -> ((Yammy) body).setAct(Yammy.DRIVEN, body.position().add(-3.5, 0.0, 3.5)), 23, (byte) -1, YAMMY_SEALED,
            (byte) -1), new Sitter(ModEntities.YAMMY, 4.5, -14.0, 0.0F, NamedEspada.SECOND, Yammy.LAST.scale(Yammy.LAST_SIZE),
            body -> ((Yammy) body).setAct(Yammy.BENT, body.position().add(0.0, 0.0, 5.0)), 8, (byte) -1, YAMMY_SEALED,
            (byte) -1)));
    /** Harribel's look sealed, as theirs: no mark drawn on her, and Tiburón her blade, its hollow dark. */
    private static final Predicate<NamedEspada> HARRIBEL_SEALED = body -> body.holePlace() < 0
            && body.tattooSpot() == null && dressed(body, 8);
    /**
     * Harribel's row, each of her turned to the soul: sealed at the west, her blade then lit; and released at the east, past
     * her release's push, her marks, her neck's plate, two fins, the great blade, the skirt's halves and two ribbons shown.
     * Her water lies 2 blocks before that one and 3 across, on open ground: no body stands in it.
     * Cascada climbs over her and falls away from the soul: only seen, as it is her goal that has it strike.
     */
    private static final Window HARRIBEL = new Window("harribel", HARRIBEL_AT, new BoundingBox(-9, 0, -20, 9, 7, -1), 2.0,
            List.of(Vec3.ZERO), new Vec3(0.0, 1.0, -5.0), List.of(new Sitter(ModEntities.HARRIBEL, -4.0, -5.0, -40.0F,
            NamedEspada.SEALED, MAN, body -> ((Harribel) body).setAct(Harribel.LIT), 0, NamedEspada.SEALED,
            HARRIBEL_SEALED), new Sitter(ModEntities.HARRIBEL, 4.0, -5.0, 40.0F, NamedEspada.RELEASED, MAN,
            body -> {
                TiburonWater.lie((Harribel) body, body.position().add(-1.3, 0.5, 1.5));
                ((Harribel) body).setAct(Harribel.FALLING);
                TiburonWater.pour((Harribel) body, body.position(), TiburonWater.FALLS, 180.0F, 20);
            }, 9, (byte) -1, HARRIBEL_SEALED)));
    /** Baraggan's look sealed, as theirs: no mark drawn on him, and Arrogante in his hand. */
    private static final Predicate<NamedEspada> BARAGGAN_SEALED = body -> body.holePlace() < 0
            && body.tattooSpot() == null && dressed(body, 10);
    /**
     * Baraggan's row: him sealed at the west, his axe then held out and going round, near east at the shot; and released at
     * the east, his robe, his necklace, his chain and Gran Caída shown, near the soul's way at the shot. He stands 7.2 off:
     * the soul is hunted here, and within 7 his ring would halve its pace and narrow its view. Between them, 8 off, he sits,
     * though on no seat, his axe not in his hand: that is counted, as it is that the two who stand are not drawn seated.
     */
    private static final Window BARAGGAN = new Window("baraggan", BARAGGAN_AT, new BoundingBox(-9, 0, -20, 9, 7, -1), 2.0,
            List.of(Vec3.ZERO), new Vec3(0.0, 1.0, -5.0), List.of(new Sitter(ModEntities.BARAGGAN, -4.0, -5.0, -40.0F,
            NamedEspada.SEALED, MAN, body -> ((Baraggan) body).setAct(Baraggan.TURNS, 90.0F), 1, (byte) -1,
            BARAGGAN_SEALED), new Sitter(ModEntities.BARAGGAN, 4.0, -6.0, 35.0F, NamedEspada.RELEASED, MAN,
            body -> ((Baraggan) body).setAct(Baraggan.TURNS, 132.0F), 4, (byte) -1, BARAGGAN_SEALED), new Sitter(
            ModEntities.BARAGGAN, 0.0, -8.0, 0.0F, NamedEspada.SEALED, MAN,
            body -> ((Baraggan) body).setAct(Baraggan.SEATED, 0.0F), 1, (byte) -1, BARAGGAN_SEALED)));
    private static final Predicate<NamedEspada> STARRK_SEALED = body -> body.holePlace() < 0
            && body.tattooSpot() == null && dressed(body, 11);
    /** Starrk's row: him sealed, up and unmarked, Los Lobos in his hand, and Lilynette made beside him, ducking; and him
     * released, both pistols level past the soul, his coat's fur and skirts and his eyepiece on him, and a still wolf. */
    private static final Window STARRK = new Window("starrk", STARRK_AT, new BoundingBox(-9, 0, -20, 9, 7, -1), 2.0,
            List.of(Vec3.ZERO), new Vec3(0.0, 1.0, -5.0), List.of(new Sitter(ModEntities.STARRK, -4.0, -5.0, -40.0F,
            NamedEspada.SEALED, MAN, body -> ((Starrk) body).bring().duck(WINDOW_TICKS), 0, NamedEspada.SEALED,
            STARRK_SEALED), new Sitter(ModEntities.STARRK, 3.0, -5.0, 65.0F, NamedEspada.RELEASED, MAN, body -> {
                ((Starrk) body).aims(true);
                PackWolf.send((Starrk) body, -1, new Vec3(-1.4, 0.0, 1.0)); }, 6, (byte) -1, STARRK_SEALED)));
    /**
     * Every beat with a row in the table, in the order they come. Of the latest to begin, set afresh as each does: where
     * the soul stood; the id of each of its bodies, by its place among them, as the client first saw them sealed, or -1;
     * and how many of them the server has put in their forms and looks, counted on the server thread.
     */
    private static final List<Window> WINDOWS = List.of(LINE_UP, GLOTONERIA, LABORATORY, ZOMMARI, NNOITRA, ULQUIORRA,
            YAMMY, HARRIBEL, BARAGGAN, STARRK);
    private static Vec3 windowFrom = Vec3.ZERO;
    private static int[] seenAs = {};
    private static volatile int formsOnServer;
    /** The id of the Grimmjow facing the soul, as the line-up saw him sealed, or -1 before then. */
    private static int grimmjowFacing = -1;
    /** How many Garra de la Pantera darts had been drawn as the released Grimmjow was made to loose his. */
    private static int grimmjowDartsBefore = -1;
    /** When this class was loaded and when the world was asked for (till then, the first), by the wall clock, in ms. */
    private static final long LOADED_AT = System.currentTimeMillis();
    private static long worldAskedAt = LOADED_AT;
    /**
     * When the last frame drawn in the world ended, in ns, or 0 outside one or past a shot; the longest wait between two
     * such, with the tick it ended in, and how many were timed, over the run and from the line-up on.
     */
    private static long lastFrameAt, longestGap, longestLineUpGap;
    private static int longestGapAt, longestLineUpGapAt, framesTimed, lineUpFramesTimed;
    /** How far Zabimaru's snake may trail its place at a turning baboon's back on the client, in blocks. */
    private static final double SNAKE_TRAIL = 0.75;
    /** How far before the soul's eyes the golem its serpent lashes at is hung, and the tag it is killed by. */
    private static final double LASHED_AHEAD = 8.0;
    private static final String LASHED_TAG = "bleach_smoke_lashed";
    /** Zabimaru's colour, as its file gives it, which Hikotsu Taihō is loosed in. */
    private static final int HIHIO_COLOUR = 0xE0483A;
    /** How far before the soul its lure is laid for the ambush's beat. */
    private static final double LAID_AHEAD = 8.0;

    private static boolean worldRequested;
    private static int ticksWaiting;
    private static int ticksInWorld;
    private static boolean finished;
    /** How many ticks the bloodline question has been open. */
    private static int bloodlineTicks;
    /** How many ticks the steps have waited on the bloodline answer. */
    private static int bloodlineWaitTicks;
    /** How many ticks the clock has waited for the server before the Soul Society checks' last ticks. */
    private static int serverWaitTicks;
    /** How long the clock has waited for the sinners of Hell alone. */
    private static int sinnerWaitTicks;
    /** How many ticks the sky beat has held the clock at its current step. */
    private static int skyWaitTicks;
    /** The first tick of each {@link #expectWithin} window that has already passed. */
    private static final Set<Integer> windowsPassed = new HashSet<>();
    /** When the player was sent into the third gate, by the clock and by the server's own tick count. */
    private static long thirdGateTpAt;
    private static int thirdGateTpTick;
    /** Where the player stood before the flash step. */
    private static Vec3 dashFrom;
    /** Where the player stood as it was mounted on the Negación light, or null before then. */
    @Nullable
    private static Vec3 negacionFrom;
    /** Where the player stood before going to Soul Society, to come back to. */
    private static Vec3 returnTo = Vec3.ZERO;
    /** The Dangai lane whose end is held for the player, or -1 before then. */
    private static int heldLane = -1;
    /** The tick the player was first seen over the Rukongai out of the Dangai, or -1 before then. */
    private static int skyFrom = -1;
    /** The tick the second Shrieker was first seen to ring, or -1 before then. */
    private static int rangFrom = -1;
    /** The soul's purified count as the Gate's Shrieker is cut down, so the Gate's credit can be checked. */
    private static int purifiedBefore = -1;
    /** How many coats and pelts had been drawn as a Bankai's first window opened, then as its last window last looked. */
    private static int coatsDrawn;
    /** How many badges had been drawn as the soul was made a lieutenant, then as its last window last looked. */
    private static int badgesDrawn;
    /** The same of haori, and of the captain. */
    private static int haoriDrawn;
    /** The same of the kosode a Substitute's soul is dressed in, as it left its body. */
    private static int garbDrawn;
    /** The same of the armour of Complete Fullbring, as the soul drew out its sword. */
    private static int suitsDrawn;
    /** How often Shunkō's bolts had been drawn as it was called up. */
    private static int boltsDrawn;
    /** What the soul had on its chest before the badge's beat put the Shihakushō's top there, by its id. */
    private static String chestBefore;
    /** How many serpents had been drawn as Hihiō Zabimaru's lash went out. */
    private static int serpentsDrawn;
    /** The player as the death beat killed it, to tell it from the one that wakes in its place, or null before then. */
    @Nullable
    private static LocalPlayer killed;
    /** Where the player stood as the death beat killed it. */
    private static Vec3 diedAt = Vec3.ZERO;
    /** Where the player stood as Hueco Mundo's blocks were set down before it, or null before then. */
    @Nullable
    private static BlockPos blocksAt;
    /** The tick the player that woke in the killed one's place was first seen, or -1 before then. */
    private static int wokeAt = -1;
    /** What the current step acts on: the Hollow to strike, the Plus to send on, or the Quincy to talk to. */
    @Nullable
    private static Entity subject;
    /** The flag as it was painted, to find it again on the page of the squad. */
    private static SquadFlag painted = SquadFlag.PLAIN;
    /** How high the player stood when Vollständig's flight began. */
    private static double flightFrom;
    /**
     * The player's health just before Vollständig was let go in the air, before the blows on Enkōsen, and after the
     * blow that Kaidō then heals.
     */
    private static float healthBefore;
    /** The tick the player landed after Vollständig, or -1 before then. */
    private static int landedAt = -1;
    /** The last line the server put on the action bar, and the tick it came, for the checks that read it. */
    @Nullable
    private static Component actionBar;
    private static int actionBarAt;
    /** The last lines the server put on the action bar, oldest first, each with its tick, for a failure to name. */
    private static final Deque<String> actionBarLines = new ArrayDeque<>();
    /**
     * The player's own fired trace that was in the level as the last action bar line to find one came, and the first
     * tick after that line: a cast's call is sent in the tick its trace is drawn, just after the trace, so this holds a
     * trace that a hitch let come and go between two of the client's ticks.
     */
    @Nullable
    private static CeroBeam traceAtCall;
    private static int traceAtCallTick;
    /** The last lines the server put in the chat, oldest first, as plain text, for the checks that read them. */
    private static final Deque<String> chatLines = new ArrayDeque<>();

    private ClientSmokeTest() {
    }

    public static boolean isEnabled() {
        return Boolean.getBoolean("bleach.smokeTest");
    }

    /**
     * Keeps each line the server puts on the action bar, which the game itself keeps out of reach, and the last few it
     * puts in the chat: a spoken line and a printed incantation come as such system lines, not as player chat.
     */
    static void onSystemChat(ClientChatReceivedEvent.System event) {
        if (event.isOverlay()) {
            actionBar = event.getMessage();
            actionBarAt = ticksInWorld;
            actionBarLines.addLast(ticksInWorld + ": \"" + actionBar.getString() + "\"");
            while (actionBarLines.size() > ACTION_BAR_LINES_KEPT) {
                actionBarLines.removeFirst();
            }
            Minecraft minecraft = Minecraft.getInstance();
            CeroBeam trace = minecraft.player == null || minecraft.level == null ? null
                    : ownCero(minecraft, minecraft.player, CeroBeam::isFired);
            if (trace != null) {
                traceAtCall = trace;
                traceAtCallTick = ticksInWorld + 1;
            }
        } else {
            chatLines.addLast(event.getMessage().getString());
            while (chatLines.size() > CHAT_LINES_KEPT) {
                chatLines.removeFirst();
            }
        }
    }

    /**
     * Times each frame drawn in the world as it ends, for the longest wait between two, where a renderer slow on CI's
     * software GL shows. No frame with no world, before the first tick, after the run or past a {@link #shot} is timed.
     */
    static void onRenderFrame(RenderFrameEvent.Post event) {
        long now = System.nanoTime();
        if (finished || Minecraft.getInstance().level == null || ticksInWorld == 0) {
            lastFrameAt = 0L;
            return;
        }
        if (lastFrameAt != 0L) {
            long gap = now - lastFrameAt;
            framesTimed++;
            if (gap > longestGap) {
                longestGap = gap;
                longestGapAt = ticksInWorld;
            }
            lineUpFramesTimed += ticksInWorld >= LINE_UP_AT ? 1 : 0;
            if (ticksInWorld >= LINE_UP_AT && gap > longestLineUpGap) {
                longestLineUpGap = gap;
                longestLineUpGapAt = ticksInWorld;
            }
        }
        lastFrameAt = now;
    }

    /**
     * Logs in one line the run's time to this tick from this class's loading and from the world's asking, and its longest
     * frame gaps with their ticks and how many frames were timed, over the run and from the line-up on.
     */
    private static void logTimes() {
        long now = System.currentTimeMillis();
        BleachMod.LOGGER.info(String.format(Locale.ROOT, "Smoke test: took %.1f s from this class's loading and %.1f s"
                        + " from the world's asking, to tick %d; its longest wait between two frames %d ms, at tick %d of"
                        + " %d timed, and %d ms from the line-up on, at tick %d of %d", (now - LOADED_AT) / 1000.0,
                (now - worldAskedAt) / 1000.0, ticksInWorld, longestGap / 1_000_000L, longestGapAt, framesTimed,
                longestLineUpGap / 1_000_000L, longestLineUpGapAt, lineUpFramesTimed));
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (finished || minecraft.getOverlay() != null) {
            return;
        }
        if (minecraft.player == null || minecraft.level == null) {
            if (!worldRequested && minecraft.screen != null) {
                worldRequested = true;
                createWorld(minecraft);
            } else if (++ticksWaiting > WORLD_TIMEOUT_TICKS) {
                fail(minecraft, "the world did not load");
            }
            return;
        }

        // The death beat's respawn makes a new player under its loading screen, during which the place line can come.
        if (killed != null && wokeAt < 0 && minecraft.player != killed) {
            wokeAt = ticksInWorld;
        }
        // Nothing counts while the world is still arriving, which no other screen shows over.
        if (minecraft.screen instanceof ReceivingLevelScreen) {
            return;
        }
        LocalPlayer player = minecraft.player;
        SoulData soul = player.getData(SoulAttachments.SOUL);
        // The clock waits for a server that sends late before the Soul Society checks' last ticks, and the sky beat holds
        // it at its steps until the court is drawn under the dome's sky, or the sand is reached.
        if (waitsForServer(minecraft, player) || skyHeld(minecraft, player)) {
            return;
        }
        // The steps wait for the bloodline answer: the first one makes a Plus, who is never asked.
        if (ticksInWorld < FIRST_STEP_TICK - 1 || soul.quincy().decided()) {
            ++ticksInWorld;
        } else if (++bloodlineWaitTicks > BLOODLINE_WAIT_TICKS) {
            fail(minecraft, "the bloodline answer never reached the server");
            return;
        }
        // The question comes as the world loads. A screenshot shows the last frame drawn, so the screen
        // gets a few ticks to be drawn before it is answered.
        if (minecraft.screen instanceof BloodlineScreen bloodline && ++bloodlineTicks >= BLOODLINE_ANSWER_TICKS) {
            shot(minecraft, "bloodline");
            bloodline.choose(BloodlineChoice.HUMAN);
        }
        expectWithin(minecraft, 2, 230, () -> soul.quincy().decided(), "the bloodline answer never reached the server");
        if (expectWithin(minecraft, 104, 135, () -> count(minecraft, DutyShinigami.class, 16.0) >= 1,
                "the summoned Shinigami on duty never reached the client")) {
            shot(minecraft, "duty");
        }
        expectWithin(minecraft, 200, 218, () -> count(minecraft, DutyShinigami.class, 16.0) == 0,
                "the Shinigami on duty never left when its time was up");
        expectWithin(minecraft, 345, 380,
                () -> horizontalDistance(player.position(), dashFrom) >= DASH_MIN_DISTANCE,
                "the flash step did not carry the player " + DASH_MIN_DISTANCE + " blocks");
        if (expectWithin(minecraft, 390, 430,
                () -> player.onGround() && player.getY() > dashFrom.y + FOOTING_MIN_HEIGHT
                        && player.level().getBlockState(player.blockPosition().below()).is(ModBlocks.REISHI_FOOTING.get()),
                "jumping while falling did not stand the player on reishi footing")) {
            shot(minecraft, "footing");
        }
        expectWithin(minecraft, 565, 620, () -> summonedSeen(minecraft),
                "the summoned Hollows and Plus never reached the client");
        if (expectWithin(minecraft, 660, 700, () -> subject instanceof Hollow hollow && hollow.isMaskCracked(),
                "a blow to the mask did not crack it")) {
            shot(minecraft, "mask");
        }
        if (expectWithin(minecraft, 740, 780, () -> soul.hunt().purified() >= 1,
                "the Asauchi kill did not purify the Hollow")) {
            shot(minecraft, "purify");
        }
        // The Plus summoned at tick 561 stands within 4 blocks too, so this follows the Plus that was sent on.
        expectWithin(minecraft, 815, 860,
                () -> subject instanceof PlusSpirit sent && sent.isRemoved() && soul.hunt().sentOn() >= 1,
                "Konsō did not send the Plus on");
        if (expectWithin(minecraft, 872, 930, () -> openRift(minecraft) != null,
                "the Garganta never opened on the client")) {
            GargantaRift rift = openRift(minecraft);
            if (rift != null) {
                look(minecraft, rift.position().add(0.0, 2.0, 0.0));
            }
        }
        if (expectWithin(minecraft, 940, 980,
                () -> nearest(minecraft, SpiderHollow.class, 6.0,
                        spider -> spider.isAlive() && isSpiderHollow(spider) && ClientSouls.isHiddenFromViewer(spider)) != null
                        && SpiritShimmer.emitted() > 0,
                "an unaware soul just below the threshold saw the Hollow or no shimmer")) {
            shot(minecraft, "unaware");
        }
        expectWithin(minecraft, 1025, 1050, player::isUsingItem, "sneak and use with the Asauchi did not start Jinzen");
        if (expectWithin(minecraft, 1080, 1140, () -> jinzenScene(minecraft) == JinzenScene.MEETING,
                "Jinzen never opened on the meeting")) {
            shot(minecraft, "jinzen");
            // Opening the screen let go of every key already; the blade stays in use while it is open.
            minecraft.options.keyUse.setDown(false);
            minecraft.options.keyShift.setDown(false);
        }
        if (expectWithin(minecraft, 1155, 1200,
                () -> jinzenStep(minecraft).map(JinzenStep::kind).orElse(null) == JinzenStepKind.QUESTION,
                "the red ribbon did not lead to the question")) {
            shot(minecraft, "jinzen_question");
        }
        expectWithin(minecraft, 1206, 1240, () -> !player.isUsingItem() && minecraft.screen == null,
                "closing the Jinzen screen did not end Jinzen");
        expectWithin(minecraft, 1250, 1290,
                () -> soul.zanpakuto().named() && ZanpakutoItem.isOwnedBy(player.getMainHandItem(), player.getUUID()),
                "learning the name did not bind the Asauchi");
        if (expectWithin(minecraft, 1300, 1340,
                () -> ZanpakutoItem.blade(player.getMainHandItem()).released() && modelOf(player.getMainHandItem()) == 1,
                "Zangetsu was not released")) {
            shot(minecraft, "shikai");
        }
        if (expectWithin(minecraft, 1366, 1400, () -> nearest(minecraft, GetsugaTensho.class, 48.0, crescent -> true) != null,
                "the Getsuga Tenshō never reached the client")) {
            shot(minecraft, "getsuga");
        }
        expectWithin(minecraft, 1452, 1475,
                () -> QuincyLogic.tier(soul) == 3 && soul.quincy().bloodline() == Bloodline.ECHT
                        && player.getMainHandItem().is(ModItems.QUINCY_CROSS.get()),
                "the Quincy setup never reached the client");
        if (expectWithin(minecraft, 1503, 1525, () -> nearest(minecraft, HeiligPfeil.class, 48.0, arrow -> true) != null,
                "no Heilig Pfeil reached the client")) {
            shot(minecraft, "heilig_pfeil");
        }
        expectWithin(minecraft, 1563, 1600,
                () -> subject instanceof LivingEntity struck && (!struck.isAlive() || struck.getHealth() < struck.getMaxHealth()),
                "the Heilig Pfeil did not strike the Hollow");
        if (expectWithin(minecraft, 1606, 1640,
                () -> soul.quincy().blut() == BlutMode.VENE && ClientSouls.appearance(player).blut() == BlutMode.VENE,
                "Blut Vene never came on")) {
            shot(minecraft, "blut_vene");
        }
        if (expectWithin(minecraft, 1651, 1680,
                () -> horizontalDistance(player.position(), dashFrom) >= DASH_MIN_DISTANCE,
                "Hirenkyaku did not carry the player " + DASH_MIN_DISTANCE + " blocks")) {
            shot(minecraft, "hirenkyaku");
        }
        expectWithin(minecraft, 1686, 1720, () -> soul.quincy().blut() == BlutMode.OFF, "Blut never ended");
        checkArts(minecraft, player, soul);
        checkQuincyWorld(minecraft, player, soul);
        checkHollowPlayer(minecraft, player, soul);
        checkMenos(minecraft);
        checkMenosPlayer(minecraft, player, soul);
        checkArrancar(minecraft, player, soul);
        checkVisored(minecraft, player, soul);
        checkVisoredMask(minecraft, player, soul);
        checkVisoredArts(minecraft, player, soul);
        checkVisoredTakeover(minecraft, player, soul);
        checkKido(minecraft, player, soul);
        checkSoulSociety(minecraft, player);
        checkDangai(minecraft, player);
        checkWaking(minecraft, player);
        checkHuecoMundoBlocks(minecraft);
        checkHuecoMundo(minecraft, player);
        checkHellGate(minecraft, soul);
        checkBosses(minecraft);
        checkGrandFisher(minecraft);
        checkBankai(minecraft, player, soul);
        checkHihioZabimaru(minecraft, player);
        checkSpirits(minecraft);
        checkBlades(minecraft);
        checkDoll(minecraft);
        checkVastoLorde(minecraft);
        checkRunuganga(minecraft);
        WINDOWS.forEach(window -> checkWindow(minecraft, window));
        checkGrimmjowArts(minecraft);
        checkFurnishings(minecraft);
        checkCopy(minecraft);
        checkImage(minecraft);
        checkPetals(minecraft, player);
        checkKageyoshi(minecraft, player);
        checkHyorinmaru(minecraft, player);
        checkShirayuki(minecraft, player);
        checkKamishini(minecraft, player);
        checkKonjiki(minecraft, player);
        checkZanka(minecraft, player);
        checkKojo(minecraft, player);
        checkPlay(minecraft, player);
        checkDragon(minecraft, player);
        checkGiant(minecraft, player);
        checkDome(minecraft, player);
        checkFlower(minecraft, player);
        checkTroupe(minecraft, player);
        checkFists(minecraft, player);
        checkOwn(minecraft, player);
        checkGotei(minecraft, player);
        checkOfficer(minecraft, player);
        checkBadge(minecraft, player);
        checkHaori(minecraft, player);
        checkCommander(minecraft, player);
        checkWitnesses(minecraft);
        checkBody(minecraft, player);
        checkFullbring(minecraft, player);
        checkAdvancedArts(minecraft, player);
        checkMasks(minecraft);
        expectWithin(minecraft, HELL_AT + 5, HELL_AT + 60, () -> inHell(minecraft, player),
                "the soul sent to Hell never stood there on the client, under Hell's own sky");
        expectWithin(minecraft, HELL_AT + 64, HELL_AT + 98, () -> TogabitoRenderer.DRAWN.size() == Togabito.Kind.values().length,
                "not every kind of sinner was drawn before the soul in Hell");
        if (expectWithin(minecraft, HELL_AT + 102, HELL_AT + 132, () -> KushanadaRenderer.drawn,
                "the warden of Hell was not drawn before the soul")) {
            shot(minecraft, "hell_warden");
            command(minecraft, "kill @e[type=bleach:kushanada]");
        }
        if (expectWithin(minecraft, HELL_AT + 105, HELL_AT + 208, () -> gateStandsOpen(minecraft),
                "the Gate of Hell called from there never stood open and empty before the soul (the action bar last read: "
                        + lastActionBar() + ")")) {
            shot(minecraft, "hell_gate_called");
        }
        if (expectWithin(minecraft, HELL_AT + 210, HELL_AT + 238, () -> HellHookRenderer.drawn > 1,
                "the Chain of Hell thrown was never drawn")) {
            shot(minecraft, "hell_chain");
        }
        if (expectWithin(minecraft, WAR_AT + 4, WAR_AT + 38, ClientSmokeTest::warDrawn,
                "not every kind of the Wandenreich's soldiers, or no pillar of its flame, was drawn before the soul")) {
            shot(minecraft, "soldiers");
        }
        if (expectWithin(minecraft, KNIGHTS_AT + 4, KNIGHTS_AT + 38, ClientSmokeTest::knightsDrawn,
                "not every one of the Sternritter was drawn before the soul with its wings")) {
            shot(minecraft, "sternritter");
        }
        expectWithin(minecraft, SHADOW_AT + 5, SHADOW_AT + 60, () -> inShadow(minecraft, player),
                "the soul sent into the Schatten Bereich never stood there on the client, under its own sky");
        if (expectWithin(minecraft, SHADOW_AT + 84, SHADOW_AT + 99, () -> ShadowPoolRenderer.drawn > 0,
                "the pool of shadow before the soul was not drawn")) {
            shot(minecraft, "schatten_bereich");
        }
        expectWithin(minecraft, SHADOW_AT + 102, SHADOW_AT + 165, () -> minecraft.level.dimension() != BleachWorlds.SCHATTEN_BEREICH,
                "the soul that walked into a Gate of the Sun was not let out to where it came from");
        if (expectWithin(minecraft, PALACE_AT + 5, PALACE_AT + 60, () -> inPalace(minecraft, player),
                "the soul sent up to the Soul King Palace never stood there on the client, under its own sky")) {
            shot(minecraft, "reiokyu");
        }
        if (expectWithin(minecraft, PALACE_AT + 72, PALACE_AT + 108, () -> TenchurenRenderer.drawn > 0 && player.getVehicle() instanceof Tenchuren,
                "no Tenchūren was drawn about the soul that sneaked on a dais")) {
            shot(minecraft, "tenchuren");
        }
        expectWithin(minecraft, PALACE_AT + 110, PALACE_AT + 200, () -> player.getVehicle() == null && player.onGround()
                        && ReiokyuPlan.Island.at(player.position()) == ReiokyuPlan.Island.ICHIBE,
                "the soul thrown from the terrace was not set down on Ichibē's island");
        if (expectWithin(minecraft, PALACE_AT + 206, PALACE_AT + 243, () -> RoyalGuardRenderer.DRAWN.contains(RoyalGuard.Person.ICHIBE),
                "Ichibē was not drawn before his dojo")) {
            shot(minecraft, "royal_guard");
        }
        if (expectWithin(minecraft, PALACE_AT + 248, PALACE_AT + 293, () -> SoulKingRenderer.drawn > 0,
                "the Soul King was not drawn with his eyes on the soul in his hall")) {
            shot(minecraft, "soul_king");
        }
        expectWithin(minecraft, PALACE_AT + 296, PALACE_AT + 336, () -> minecraft.level.dimension() != BleachWorlds.REIOKYU,
                "the soul let down from the Soul King Palace is still there");
        if (expectWithin(minecraft, WAHRWELT_AT + 5, WAHRWELT_AT + 60, () -> inWahrwelt(minecraft, player),
                "the soul sent into Wahrwelt never stood there on the client, under its own sky")) {
            shot(minecraft, "wahrwelt");
        }
        expectWithin(minecraft, WAHRWELT_AT + 64, WAHRWELT_AT + 86, () -> minecraft.level.dimension() != BleachWorlds.WAHRWELT,
                "the soul let out of Wahrwelt is still there");
        expectWithin(minecraft, NNOITRA_AT + 5, NNOITRA_AT + 39, () -> NamedEspadaRenderer.armsRaisedIn(seenAs[0]) == 1,
                "the Nnoitra winding up to his great sweep was not drawn with one arm raised");
        expectWithin(minecraft, NNOITRA_AT + 8, NNOITRA_AT + 39, () -> NamedEspadaRenderer.armsRaisedIn(seenAs[2]) == 5,
                "the released Nnoitra, one of his six arms gone, was not drawn with the other five raised");
        checkCrescent(minecraft);
        expectWithin(minecraft, ULQUIORRA_AT + 5, ULQUIORRA_AT + 39, () -> NamedEspadaRenderer.armsRaisedIn(seenAs[0]) == 1
                        && NamedEspadaRenderer.raisedIn(seenAs[2]),
                "Ulquiorra was not drawn with one arm raised, his free hand up, or with both, gathering his spear");
        // Between the shot and the kill his third body does as he does beaten, though it is not.
        if (ticksInWorld == ULQUIORRA_AT + 41) {
            onServer(minecraft, seenAs[2], Ulquiorra.class, his -> his.setWinds(Ulquiorra.END));
        }
        expectWithin(minecraft, ULQUIORRA_AT + 42, ULQUIORRA_AT + 60, ClientSmokeTest::ulquiorraFades,
                "Ulquiorra, his hand held out as he is beaten, was never drawn with a part of him gone to dust");
        expectWithin(minecraft, HARRIBEL_AT + 5, HARRIBEL_AT + 39, () -> hollowLit(minecraft),
                "Harribel's blade never reached the client with its hollow lit, or in a model of its own");
        expectWithin(minecraft, HARRIBEL_AT + 6, HARRIBEL_AT + 39, () -> waterLies(minecraft),
                "Harribel's water never reached the client unhidden, or was not drawn");
        expectWithin(minecraft, HARRIBEL_AT + 7, HARRIBEL_AT + 39, () -> TiburonWaterRenderer.wallDrawn,
                "no strip of Cascada's wall was drawn as it fell");
        expectWithin(minecraft, STARRK_AT + 5, STARRK_AT + 38, () -> lilynetteDucks(minecraft),
                "Lilynette never reached the client ducking and unhidden, or was not drawn so");
        expectWithin(minecraft, STARRK_AT + 6, STARRK_AT + 37, () -> PackWolfRenderer.drawn > 0,
                "no still wolf of Starrk's pack was drawn");
        if (finished) {
            return;
        }

        WINDOWS.forEach(window -> stepWindow(minecraft, window));
        switch (ticksInWorld) {
            case FIRST_STEP_TICK -> {
                checkTable(minecraft);
                checkDark(minecraft);
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                // No Garganta, wandering Plus or first Hollow comes on its own: every Hollow here is summoned.
                command(minecraft, "gamerule doMobSpawning false");
                command(minecraft, "bleach soul @s plus");
            }
            case 80 -> {
                expect(minecraft, soul.state() == SoulState.PLUS && soul.chainMaxTicks() > 0,
                        "the client never saw the Plus and its chain");
                command(minecraft, "bleach reiryoku @s 500");
            }
            // A Shinigami on duty, 4 blocks ahead and facing the Plus. It stays past 180, when the player stops being a
            // Plus: cutting the hour's chain to 30 seconds at 140 makes the Plus due a visit, and none comes down on its
            // own while this one stands within 128 blocks.
            case 82 -> {
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                command(minecraft, "summon bleach:duty_shinigami ~ ~ ~4 {Lifetime:110,Rotation:[180f,0f]}");
            }
            case 100 -> BleachNetwork.requestReiatsuToggle();
            case 140 -> {
                expect(minecraft, soul.isReiatsuReleased(), "the release key did not release reiatsu");
                command(minecraft, "bleach chain @s 30");
            }
            case 180 -> {
                expect(minecraft, SoulLogic.isEncroaching(soul), "a 30-second chain is not encroaching");
                command(minecraft, "bleach soul @s hollow");
            }
            case 220 -> {
                expect(minecraft, soul.state() == SoulState.HOLLOW, "the client never saw the Hollow");
                minecraft.setScreen(new SoulStatsScreen());
                command(minecraft, "advancement grant @s only bleach:grand_fisher");
            }
            case 224 -> {
                expect(minecraft, minecraft.screen instanceof SoulStatsScreen stats && stats.funButton() != null && !stats.next().isEmpty(), "the soul screen offered no page of fun things, or never said what is next");
                if (minecraft.screen instanceof SoulStatsScreen stats && stats.funButton() != null) {
                    stats.funButton().onPress();
                }
            }
            case 230 -> {
                expect(minecraft, minecraft.screen instanceof FunScreen page && page.rows().size() > 6, "the page of fun things never came");
                shot(minecraft, "fun");
                open(minecraft, FunThing.TROPHY);
            }
            case 236 -> {
                expect(minecraft, minecraft.screen instanceof TrophyScreen page && page.stands().size() == Trophy.values().length
                        && page.stands().get(Trophy.GRAND_FISHER.ordinal()) == TrophyPage.Stand.HANDED, "the Trophies page never came, or without the one just won");
                shot(minecraft, "trophies");
                command(minecraft, "advancement revoke @s only bleach:grand_fisher");
                command(minecraft, "clear @s bleach:trophy_grand_fisher");
                minecraft.setScreen(new SoulStatsScreen());
            }
            case 240 -> {
                expect(minecraft, minecraft.screen instanceof SoulStatsScreen stats && stats.kidoButton() == null
                        && stats.guideButton() != null, "the soul screen offered a Hollow the Kidō page, or not the guide");
                if (minecraft.screen instanceof SoulStatsScreen stats && stats.guideButton() != null) {
                    stats.guideButton().onPress();
                }
            }
            case 245 -> {
                expect(minecraft, minecraft.screen instanceof GuideScreen guide && guide.rows().size() > 10
                        && guide.rows().stream().anyMatch(row -> row.mark() == GuideRow.Mark.NOW),
                        "the guide's page never came");
                shot(minecraft, "guide");
                command(minecraft, "bleach mission @s give feed");
                command(minecraft, "bleach pet @s give fox");
                command(minecraft, "bleach ride @s give eel");
                if (minecraft.screen instanceof GuideScreen guide && guide.funButton() != null) {
                    guide.funButton().onPress();
                }
            }
            case 248 -> open(minecraft, FunThing.PET);
            case 252 -> {
                expect(minecraft, minecraft.screen instanceof PetScreen page && page.board() != null && page.board().along().filter(PetKind.FOX::equals).isPresent(),
                        "the Little Friends page never came, or without the fox");
                shot(minecraft, "pets");
                if (minecraft.screen instanceof PetScreen page) {
                    page.onClose();
                }
                open(minecraft, FunThing.MISSION);
            }
            case 256 -> {
                expect(minecraft, minecraft.screen instanceof MissionScreen page && page.board() != null && page.board().cards().stream().anyMatch(card ->
                        card.mission() == Mission.FEED && card.stand() == MissionPage.Stand.RUNNING), "the Missions page never came, or without the one under way");
                shot(minecraft, "missions");
                // The Friends page, with nobody else in the game, and two made-up friends in the corner behind it.
                MatesHud.set(List.of(new FriendsPage.Mate(player.getUUID(), "Friend", 0.6F, 0.8F, player.level().dimension().location(), player.position().add(9.0, 0.0, 9.0).toVector3f()),
                        new FriendsPage.Mate(UUID.randomUUID(), "Far", 0.2F, 0.1F, BleachMod.id("soul_society"), player.position().toVector3f())));
                minecraft.setScreen(new FriendsScreen(null));
            }
            case 259 -> {
                expect(minecraft, minecraft.screen instanceof FriendsScreen page && page.hasCome() && page.rows().isEmpty(), "the Friends page never came");
                shot(minecraft, "friends");
                MatesHud.set(List.of());
                minecraft.setScreen(new KeysScreen(null));
            }
            case 260 -> {
                expect(minecraft, minecraft.screen instanceof KeysScreen page && page.lines().stream().anyMatch(line -> line.id().equals("devour") && line.now()), "the page of keys does not tell a Hollow how to eat");
                shot(minecraft, "keys");
                // Now a Shinigami, with a full reserve and nothing slowing them down.
                minecraft.setScreen(null);
                if (soul.isReiatsuReleased()) {
                    BleachNetwork.requestReiatsuToggle();
                }
                command(minecraft, "bleach reiryoku @s 500 500");
                command(minecraft, "effect clear @s");
                command(minecraft, "bleach soul @s shinigami");
                command(minecraft, "bleach stat @s hoho 10");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
            }
            case 262 -> {
                // Split over two ticks so the burst of commands reads as two.
                command(minecraft, "item replace entity @s hotbar.8 with bleach:asauchi");
                command(minecraft, "item replace entity @s armor.chest with bleach:shihakusho_kosode");
                command(minecraft, "item replace entity @s armor.legs with bleach:shihakusho_hakama");
                command(minecraft, "item replace entity @s armor.feet with bleach:waraji");
                command(minecraft, "setblock ~2 ~ ~ bleach:tailoring_table");
                command(minecraft, "setblock ~ ~ ~2 bleach:closet");
                command(minecraft, "setblock ~ ~1 ~2 bleach:closet[half=upper]");
                command(minecraft, "summon bleach:academy_instructor ~-2 ~ ~");
                command(minecraft, "summon bleach:wounded_shinigami ~-2 ~ ~3");
            }
            case 264 -> command(minecraft, "arena");
            case 268 -> {
                expect(minecraft, minecraft.screen instanceof ArenaScreen page && page.board().beginnings().size() == 1 && page.startButton().visible, "the Hollow arena's page never came");
                shot(minecraft, "arena");
                command(minecraft, "race");
            }
            case 272 -> {
                expect(minecraft, minecraft.screen instanceof RaceScreen page && page.board().lanes().size() == RaceTrack.values().length && page.aloneButton(RaceTrack.ROOFS).active, "the races' page never came");
                shot(minecraft, "races");
                command(minecraft, "treasure");
            }
            case 276 -> {
                expect(minecraft, minecraft.screen instanceof HuntScreen page && (page.board().land().isPresent() || page.board().not().isPresent()) && page.aloneButton().visible, "the treasure hunts' page never came");
                shot(minecraft, "treasure");
                command(minecraft, "rides");
            }
            case 280 -> {
                expect(minecraft, minecraft.screen instanceof RideScreen page && page.board().cards().get(RideKind.EEL.ordinal()).ride().isPresent() && page.callButton().visible, "the page of the animals to ride never came, or without the eel");
                shot(minecraft, "rides");
                command(minecraft, "fish");
            }
            case 284 -> {
                expect(minecraft, minecraft.screen instanceof FishScreen page && page.board().fish().size() == SpiritFish.values().length, "the fish book never came");
                shot(minecraft, "fish");
                command(minecraft, "emote");
            }
            case 288 -> {
                expect(minecraft, minecraft.screen instanceof EmoteScreen, "the page of poses and dances never came");
                shot(minecraft, "emotes");
                if (minecraft.screen instanceof EmoteScreen page) {
                    page.button(Emote.STOMP).onPress();
                }
            }
            case 293 -> {
                expect(minecraft, minecraft.screen == null && ClientEmotes.of(player) == Emote.STOMP && !minecraft.options.getCameraType().isFirstPerson(), "the player does not dance, or cannot see itself");
                shot(minecraft, "dance");
                minecraft.options.keyAttack.setDown(true);
            }
            case 295 -> {
                minecraft.options.keyAttack.setDown(false);
                expect(minecraft, ClientEmotes.of(player) == null, "a blow did not end the dance");
                BlockPos closet = BlockPos.containing(player.getX(), player.getY(), player.getZ() + 2.0);
                minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(closet), Direction.NORTH, closet, false));
            }
            case 300 -> {
                expect(minecraft, minecraft.screen instanceof ClosetScreen, "the closet's page never came");
                // All players share their model: none may keep what one danced.
                expect(minecraft, minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer shared && shared.getModel().head.zRot == 0.0F && shared.getModel().body.zRot == 0.0F && shared.getModel().rightLeg.x == -1.9F, "the dance stayed in the model");
                if (minecraft.screen instanceof ClosetScreen page) {
                    page.pick(15);
                    page.pick(ClothesLook.Picture.FLAMES);
                    page.pick(Extra.STRAW_HAT);
                }
            }
            case 306 -> {
                ItemStack kosode = player.getItemBySlot(EquipmentSlot.CHEST);
                expect(minecraft, Closet.look(kosode).picture() == ClothesLook.Picture.FLAMES, "the closet did not dress the kosode");
                expect(minecraft, ClothesTextures.of(kosode, ShihakushoLayer.OUTER, false) != ShihakushoLayer.OUTER, "the dressed kosode has no texture of its own");
                expect(minecraft, Closet.look(kosode).extras().containsKey(Extra.STRAW_HAT) && ExtrasLayer.drawnFrames() > 0, "the closet put no hat on");
                shot(minecraft, "closet");
                minecraft.setScreen(null);
                command(minecraft, "setblock ~ ~ ~2 air");
            }
            case 308 -> {
                expect(minecraft, soul.state() == SoulState.SHINIGAMI && soul.tier(PowerPath.SHINIGAMI) >= 1,
                        "the client never saw the Shinigami");
                expect(minecraft, player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SHIHAKUSHO_KOSODE.get())
                                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SHIHAKUSHO_HAKAMA.get())
                                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.WARAJI.get()),
                        "the player is not wearing the Shihakushō");
                expect(minecraft, ClientSouls.appearance(player).bladeSheathed(),
                        "the Asauchi in the hotbar is not sheathed at the hip");
                shot(minecraft, "gear");
                BlockPos table = BlockPos.containing(player.getX() + 2.0, player.getY(), player.getZ());
                minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
            }
            case 320 -> {
                expect(minecraft, minecraft.screen instanceof TailoringScreen, "the Tailoring Table did not open");
                player.closeContainer();
                List<AcademyInstructor> instructors = instructorsNear(minecraft, 6.0);
                expect(minecraft, !instructors.isEmpty(), "the summoned instructor never reached the client");
                if (!instructors.isEmpty()) {
                    minecraft.gameMode.interact(player, instructors.get(0), InteractionHand.MAIN_HAND);
                }
            }
            case 340 -> {
                expect(minecraft, minecraft.screen instanceof NpcDialogueScreen,
                        "talking to the instructor did not open the dialogue");
                minecraft.setScreen(null);
                dashFrom = player.position();
                BleachNetwork.requestFlashStep(1.0F, 0.0F);
            }
            case 380 -> command(minecraft, "tp @s ~ ~12 ~");
            // Pressing jump again while falling, through the real key, asks for footing.
            case 386 -> minecraft.options.keyJump.setDown(true);
            case 388 -> minecraft.options.keyJump.setDown(false);
            // Meanwhile it takes a picture of itself up there, in a pose.
            case 430 -> {
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:camera");
                command(minecraft, "give @s paper");
            }
            case 434 -> minecraft.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            case 440 -> {
                expect(minecraft, minecraft.screen instanceof CameraScreen && CameraView.isUp() && minecraft.options.hideGui, "the camera is not before the player's eye");
                if (minecraft.screen instanceof CameraScreen page) {
                    CameraView.setSelf(true);
                    page.strike(Optional.of(Emote.VICTORY));
                }
            }
            case 448 -> {
                expect(minecraft, CameraView.isSelf() && ClientEmotes.of(player) == Emote.VICTORY, "the player is not posing for its picture");
                shot(minecraft, "camera");
                if (minecraft.screen instanceof CameraScreen page) {
                    page.press();
                }
            }
            case 454 -> {
                expect(minecraft, minecraft.screen instanceof PictureScreen, "no picture came of it");
                shot(minecraft, "picture");
                if (minecraft.screen instanceof PictureScreen page) {
                    page.keep();
                }
            }
            case 464 -> {
                expect(minecraft, minecraft.screen instanceof AlbumScreen page && page.board().photos().size() == 1 && page.shown() != null && PictureBook.ready(page.shown().id()).isPresent(), "the picture is not in the album, or the album does not show it");
                expect(minecraft, !CameraView.isUp() && !minecraft.options.hideGui && ClientEmotes.of(player) == null, "the camera is still up");
                shot(minecraft, "album");
                // Printed, it goes into the hand that is free then.
                command(minecraft, "item replace entity @s weapon.mainhand with air");
                if (minecraft.screen instanceof AlbumScreen page) {
                    page.print();
                }
                minecraft.setScreen(null);
            }
            case 470 -> {
                // One of the tournament's masked fighters before the player, and the page of the cups. The world is still peaceful, so it says that none can begin.
                command(minecraft, "execute rotated ~ 0 run summon bleach:cup_fighter ^ ^ ^4 {NoAI:1b,Rotation:[180f,0f],Contender:" + Contender.VESPER.ordinal() + "}");
                command(minecraft, "snow");
            }
            case 475 -> {
                expect(minecraft, minecraft.screen instanceof SnowScreen page && page.board() != null && !page.dollButton().active, "the page of snow days never came");
                shot(minecraft, "snow_page");
                command(minecraft, "hide");
            }
            case 480 -> {
                expect(minecraft, minecraft.screen instanceof HideScreen page && page.board().grounds().size() == HidePlace.values().length && page.playButton(HidePlace.STORE, HideWish.SEEK).active == page.board().not().isEmpty(), "the page of hide-and-seek never came");
                shot(minecraft, "hide");
                command(minecraft, "squad");
            }
            // A squad, made as it is offered, and its flag painted.
            case 484 -> {
                expect(minecraft, minecraft.screen instanceof SquadScreen page && page.board() != null && page.board().own().isEmpty(), "the squad's page never came");
                if (minecraft.screen instanceof SquadScreen page) {
                    page.make();
                }
            }
            case 487 -> {
                expect(minecraft, minecraft.screen instanceof SquadScreen page && page.board().own().isPresent() && page.board().flies().isPresent(), "no squad was made");
                shot(minecraft, "squad");
                if (minecraft.screen instanceof SquadScreen page) {
                    page.paint();
                }
                if (minecraft.screen instanceof FlagScreen page) {
                    page.take(FlagScreen.Tool.PICTURE);
                    page.use(6, 6);
                    painted = page.flag();
                }
            }
            case 489 -> {
                expect(minecraft, minecraft.screen instanceof FlagScreen, "the page to paint on is not there");
                shot(minecraft, "flag");
                minecraft.screen.onClose();
            }
            case 492 -> {
                expect(minecraft, minecraft.screen instanceof SquadScreen page && page.board().own().map(SquadLook::flag).filter(painted::equals).isPresent(), "the painted flag was not kept");
                // A flag in the hand and one on its pole show it.
                command(minecraft, "item replace entity @s weapon.offhand with bleach:squad_flag");
                int[] owner = UUIDUtil.uuidToIntArray(player.getUUID());
                command(minecraft, String.format(Locale.ROOT, "setblock ~ ~ ~3 bleach:giant_squad_flag[rotation=8]{squad:{owner:[I;%d,%d,%d,%d]}}", owner[0], owner[1], owner[2], owner[3]));
                command(minecraft, "tournament");
            }
            case 496 -> {
                expect(minecraft, minecraft.screen instanceof TournamentScreen page && page.board().lanes().size() == Cup.values().length && page.board().lane(Cup.BRONZE).open()
                        && page.aloneButton(Cup.BRONZE).active == page.board().not().isEmpty() && !page.aloneButton(Cup.GOLD).active, "the tournament's page never came");
                shot(minecraft, "tournament");
                minecraft.setScreen(null);
                Bracket bracket = Bracket.draw(List.of(new Bracket.Entry(null, null, player.getGameProfile().getName())), Cup.SILVER.contenders(), player.getRandom());
                bracket.settle(0, player.getRandom());
                TournamentHud.set(new TournamentView(Cup.SILVER, bracket.entries(), bracket.winners(), 1, 0, false));
            }
            case 500 -> {
                expect(minecraft, TournamentHud.drawnFrames() > 0, "the bracket is not on the screen");
                expect(minecraft, CupFighterRenderer.drawn().contains(Contender.VESPER), "the tournament's fighter was never drawn");
                shot(minecraft, "bracket");
                TournamentHud.set(null);
                command(minecraft, "kill @e[type=bleach:cup_fighter]");
                command(minecraft, "item replace entity @s weapon.offhand with air");
                command(minecraft, "setblock ~ ~ ~3 air");
            }
            // The picture on a wall before the player, and its page.
            case 501 -> command(minecraft, "fill ~-1 ~ ~3 ~1 ~2 ~3 stone");
            case 503 -> {
                expect(minecraft, Print.of(player.getMainHandItem()) != null, "no picture was printed");
                BlockPos wall = BlockPos.containing(player.getX(), player.getY() + 1.0, player.getZ() + 3.0);
                minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall).add(0.0, 0.0, -0.5), Direction.NORTH, wall, false));
            }
            case 506 -> {
                subject = nearest(minecraft, WallPicture.class, 5.0, hung -> hung.size() == 2 && hung.print() != null);
                expect(minecraft, subject != null, "the picture does not hang on the wall");
                if (subject != null) {
                    minecraft.gameMode.interact(player, subject, InteractionHand.MAIN_HAND);
                }
            }
            case 509 -> {
                expect(minecraft, minecraft.screen instanceof PrintScreen page && !page.board().held() && page.board().kept(), "the page of the picture on the wall never came");
                // It was asked for as the flags were drawn, and the answer, or news of what was painted since, takes a moment.
                expect(minecraft, SquadBook.look(player.getUUID()) != null && SquadBook.look(player.getUUID()).look().flag().equals(painted), "the flags in the hand and on the pole do not show what was painted");
                shot(minecraft, "wall_picture");
                command(minecraft, "kill @e[type=bleach:wall_picture]");
                command(minecraft, "item replace entity @s weapon.mainhand with air");
                command(minecraft, "fill ~-1 ~ ~3 ~1 ~2 ~3 air");
                minecraft.setScreen(new BadgeScreen(null));
            }
            case 512 -> {
                expect(minecraft, BadgeLayer.drawnFrames() > 0, "nobody was seen with a badge of its squad");
                shot(minecraft, "badges");
                minecraft.setScreen(new StyleScreen(null));
            }
            case 515 -> {
                shot(minecraft, "squad_stars");
                minecraft.setScreen(new SoulStatsScreen());
            }
            // A screenshot shows the last frame drawn, so it waits a moment for the screen to be drawn.
            case 518 -> shot(minecraft, "stats");
            case 520 -> expect(minecraft, minecraft.screen instanceof SoulStatsScreen stats && stats.kidoButton() != null,
                    "the soul screen offered a new Shinigami no Kidō page");
            case 524 -> {
                minecraft.setScreen(null);
                command(minecraft, "setblock ~ ~ ~2 bleach:stove[facing=north]");
                // Just what goes into the rice balls, so that the bag is as it was after.
                command(minecraft, "give @s wheat_seeds 4");
                command(minecraft, "give @s dried_kelp");
            }
            case 532 -> {
                BlockPos stove = BlockPos.containing(player.getX(), player.getY(), player.getZ() + 2.0);
                minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(stove), Direction.NORTH, stove, false));
            }
            case 540 -> {
                expect(minecraft, minecraft.screen instanceof KitchenScreen page && page.board().cards().size() == Kitchen.menu().size(), "the kitchen's page never came");
                shot(minecraft, "kitchen");
                if (minecraft.screen instanceof KitchenScreen page) {
                    page.choose(BleachMod.id("kitchen/onigiri"));
                    page.cookButton().onPress();
                }
            }
            case 549 -> {
                BlockPos stove = BlockPos.containing(player.getX(), player.getY(), player.getZ() + 2.0);
                expect(minecraft, minecraft.level.getBlockEntity(stove) instanceof StoveBlockEntity pot && pot.phase().isHot() && pot.dish().is(ModItems.DISHES.get(Dish.ONIGIRI).get()), "nothing cooks on the stove");
                command(minecraft, "setblock ~ ~ ~2 air");
            }
            case 550 -> minecraft.setScreen(null);
            // Hollows vanish on Peaceful. Back on the ground, off the footing and facing north, 24 blocks north of
            // here, where every later spot is laid out.
            case 560 -> {
                command(minecraft, "difficulty easy");
                command(minecraft, "tp @s ~ -60 ~-24 180 0");
            }
            case 561 -> {
                command(minecraft, "summon bleach:spider_hollow ~-4 ~ ~-6 " + STILL);
                command(minecraft, "summon bleach:hexapodus ~-1.5 ~ ~-6 " + STILL);
                command(minecraft, "summon bleach:hound_hollow ~1.5 ~ ~-6 " + STILL);
                command(minecraft, "summon bleach:serpent_hollow ~4 ~ ~-7 " + STILL);
                command(minecraft, "summon bleach:fishbone_d ~ ~ ~-11 " + STILL);
                command(minecraft, "summon bleach:plus ~-2 ~ ~-3 " + STILL);
                command(minecraft, "summon bleach:bat_hollow ~2 ~2 ~-5 " + STILL);
                command(minecraft, "summon bleach:brute_hollow ~7 ~ ~-9 " + STILL);
                command(minecraft, "summon bleach:scorpion_hollow ~-7 ~ ~-8 " + STILL);
                command(minecraft, "summon bleach:sand_lizard ~0.5 ~ ~-4 " + STILL);
            }
            case 600 -> shot(minecraft, "hollows");
            // Each thing summoned gets twenty ticks or more to reach the client before it is looked for.
            case 625 -> command(minecraft, "summon bleach:spider_hollow ~ ~ ~-2.5 " + STILL);
            case 650 -> aimAtMask(minecraft, "the Spider Hollow in front of the player never reached the client");
            // Slot 0 is empty, so this is a bare hand.
            case 654 -> {
                if (subject != null) {
                    minecraft.gameMode.attack(player, subject);
                }
            }
            case 705 -> command(minecraft, "kill @e[type=bleach:spider_hollow,distance=..4]");
            case 706 -> command(minecraft, "summon bleach:spider_hollow ~ ~ ~-2.5 {NoAI:1b,Rotation:[0f,0f],Health:1f}");
            // The Asauchi, put in the last hotbar slot at tick 262.
            case 708 -> player.getInventory().selected = 8;
            case 730 -> aimAtMask(minecraft, "the weakened Spider Hollow never reached the client");
            case 732 -> {
                if (subject != null) {
                    minecraft.gameMode.attack(player, subject);
                }
            }
            case 785 -> command(minecraft, "summon bleach:plus ~ ~ ~-2 " + STILL);
            case 805 -> minecraft.options.keyShift.setDown(true);
            case 810 -> {
                subject = nearest(minecraft, PlusSpirit.class, 3.0, plus -> plus.isAlive() && !plus.isDeparting());
                expect(minecraft, subject != null, "the Plus in front of the player never reached the client");
                if (subject != null) {
                    look(minecraft, subject.getEyePosition());
                }
            }
            // The interaction carries the sneak with it, so the server sees Konsō.
            case 812 -> {
                if (subject != null) {
                    minecraft.gameMode.interact(player, subject, InteractionHand.MAIN_HAND);
                }
            }
            case 818 -> minecraft.options.keyShift.setDown(false);
            case 870 -> command(minecraft, "bleach garganta @s spider");
            case 915 -> shot(minecraft, "garganta");
            case 932 -> command(minecraft, "kill @e[type=#bleach:hollows]");
            case 935 -> {
                // Just below the threshold with no power awakened. The Hollow state at tick 180 left a Hollow tier.
                command(minecraft, "bleach soul @s human");
                command(minecraft, "bleach tier @s shinigami 0");
                command(minecraft, "bleach tier @s hollow 0");
                command(minecraft, "bleach reiryoku @s 22 22");
                command(minecraft, "summon bleach:spider_hollow ~ ~ ~-3 {NoAI:1b}");
            }
            case 985 -> {
                command(minecraft, "kill @e[type=#bleach:hollows]");
                command(minecraft, "kill @e[type=bleach:plus]");
                command(minecraft, "difficulty peaceful");
            }
            // A Shinigami again, a fresh Asauchi in hand whose bond is full and has settled on Zangetsu,
            // looking up and away so the Getsuga Tenshō carves nothing.
            case 1000 -> {
                command(minecraft, "bleach soul @s shinigami");
                command(minecraft, "bleach reiryoku @s 500 500");
                command(minecraft, "effect clear @s");
                command(minecraft, "clear @s bleach:asauchi");
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:asauchi");
                command(minecraft, "item replace entity @s weapon.offhand with air");
                command(minecraft, "tp @s ~ ~ ~ 180 -30");
                command(minecraft, "bleach zanpakuto @s spirit bleach:zangetsu");
                command(minecraft, "bleach zanpakuto @s bond 1000");
            }
            // Jinzen through the real keys: sneak, then hold use with the Asauchi in hand.
            case 1015 -> minecraft.options.keyShift.setDown(true);
            case 1020 -> {
                expect(minecraft, soul.zanpakuto().bond() == 1000 && soul.zanpakuto().spirit().isPresent(),
                        "the bond never reached the client");
                minecraft.options.keyUse.setDown(true);
            }
            // The page a sword of one's own is drawn on, opened without a word to the server, so that the test waits behind it.
            case 1120 -> {
                JinzenScreen screen = jinzenScreen(minecraft);
                expect(minecraft, screen != null && screen.offer() != null && !screen.offer().made(), "the sitting offered no sword of one's own");
                if (screen != null && screen.offer() != null) {
                    minecraft.setScreen(new SwordScreen(screen.session(), screen.offer(), 0L, screen));
                }
            }
            case 1124 -> {
                expect(minecraft, minecraft.screen instanceof SwordScreen, "the page of one's own sword did not open");
                if (minecraft.screen instanceof SwordScreen page) {
                    page.draw(SwordDesign.PLAIN.with(SwordDesign.Shape.SCYTHE).with(SwordDesign.Guard.STAR));
                    page.open(1);
                    page.resize(minecraft, page.width, page.height); // While nobody writes in any of its boxes.
                }
                for (SwordDesign.Shape shape : SwordDesign.Shape.values()) {
                    for (SwordDesign.Guard guard : SwordDesign.Guard.values()) {
                        ItemStack sword = OwnSwords.shown(SwordDesign.PLAIN.with(shape).with(guard), true);
                        expect(minecraft, minecraft.getItemRenderer().getModel(sword, minecraft.level, null, 0).getParticleIcon().contents().name()
                                .equals(BleachMod.id("item/own/hilt_" + shape.getSerializedName()))
                                && minecraft.getItemColors().getColor(sword, 1) == (0xFF000000 | SwordDesign.PLAIN.blade()), "a sword of this make is not drawn: " + shape + " " + guard);
                        float size = 0.0F;
                        for (int more : new int[]{0, OwnSwords.GREAT, OwnSwords.GIANT}) {
                            sword.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(OwnSwords.model(shape, guard) + more));
                            BakedModel great = minecraft.getItemRenderer().getModel(sword, minecraft.level, null, 0);
                            float now = great.getTransforms().thirdPersonRightHand.scale.x();
                            expect(minecraft, now > size && great.getParticleIcon().contents().name().equals(BleachMod.id("item/own/hilt_" + shape.getSerializedName())),
                                    "in Bankai it is no greater: " + shape + " " + guard + " " + more);
                            size = now;
                        }
                    }
                }
            }
            case 1130 -> {
                shot(minecraft, "own_sword");
                if (minecraft.screen instanceof SwordScreen page) {
                    page.open(2);
                    page.pick(15);
                    expect(minecraft, page.design().blade() == ClosetScreen.COLOURS[15], "the blade took no colour");
                    page.onClose();
                }
            }
            case 1150 -> {
                JinzenScreen screen = jinzenScreen(minecraft);
                Optional<JinzenStep> step = jinzenStep(minecraft);
                expect(minecraft, screen != null && step.isPresent(), "the Jinzen screen showed no ribbons to take");
                if (screen != null && step.isPresent()) {
                    screen.answer(step.get().highlight());
                }
            }
            // Closing the screen lets go of the blade, as pressing Escape would.
            case 1205 -> minecraft.setScreen(null);
            case 1245 -> command(minecraft, "bleach zanpakuto @s name");
            case 1295 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            // Held for a second, then let go: a Getsuga Tenshō of two-thirds charge.
            case 1345 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case 1365 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_RELEASE);
            // As the soul screen key opens it.
            case 1420 -> {
                if (minecraft.player != null && minecraft.screen == null) {
                    minecraft.setScreen(new SoulStatsScreen());
                }
            }
            case 1425 -> shot(minecraft, "stats_zanpakuto");
            case 1440 -> minecraft.setScreen(null);
            // An Echt Quincy of the third tier, no longer a Shinigami, in the Quincy garb with the Cross in
            // hand, facing north towards a still Hollow. Hollows vanish on Peaceful.
            case 1450 -> {
                command(minecraft, "difficulty easy");
                command(minecraft, "clear @s");
                command(minecraft, "effect clear @s");
                command(minecraft, "bleach soul @s human");
                command(minecraft, "bleach tier @s shinigami 0");
                command(minecraft, "bleach quincy @s bloodline echt");
                command(minecraft, "bleach tier @s quincy 3");
                command(minecraft, "bleach reiryoku @s 200 200");
                command(minecraft, "bleach quincy @s reishi 200");
                command(minecraft, "tp @s ~ ~ ~ 180 0");
            }
            case 1451 -> {
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:quincy_cross");
                command(minecraft, "item replace entity @s armor.chest with bleach:quincy_tunic");
                command(minecraft, "item replace entity @s armor.legs with bleach:quincy_trousers");
                command(minecraft, "item replace entity @s armor.feet with bleach:quincy_shoes");
                command(minecraft, "summon bleach:spider_hollow ~ ~ ~-6 " + STILL);
            }
            // The first arrow goes up and north at 45 degrees, into an empty sky, drawn through the real use key.
            case 1476 -> look(minecraft, player.getEyePosition().add(0.0, 10.0, -10.0));
            case 1478 -> minecraft.options.keyUse.setDown(true);
            case 1490 -> {
                expect(minecraft, player.isUsingItem(), "holding use with the Quincy Cross did not draw the bow");
                shot(minecraft, "heilig_bogen");
            }
            case 1502 -> minecraft.options.keyUse.setDown(false);
            // The second goes at the Hollow, too far off for the use key to reach it instead.
            case 1535 -> {
                subject = nearest(minecraft, SpiderHollow.class, SUMMONED_RANGE,
                        spider -> spider.isAlive() && isSpiderHollow(spider));
                expect(minecraft, subject != null, "the Spider Hollow in front of the Quincy never reached the client");
                if (subject != null) {
                    look(minecraft, subject.getBoundingBox().getCenter());
                }
            }
            case 1538 -> minecraft.options.keyUse.setDown(true);
            case 1562 -> minecraft.options.keyUse.setDown(false);
            case 1605 -> BleachNetwork.requestQuincyKey(QuincyKey.BLUT);
            case 1645 -> {
                command(minecraft, "kill @e[type=#bleach:hollows]");
                command(minecraft, "difficulty peaceful");
            }
            // Holding the Cross, so the movement key's dash is Hirenkyaku.
            case 1650 -> {
                dashFrom = player.position();
                BleachNetwork.requestFlashStep(1.0F, 0.0F);
            }
            case 1685 -> BleachNetwork.requestQuincyKey(QuincyKey.BLUT_OFF);
            case 1690 -> minecraft.setScreen(new SoulStatsScreen());
            case 1695 -> shot(minecraft, "stats_quincy");
            // A bow of its own, made on its page, its move done into the sky, drawn in the glove's first shot and let go again after it.
            case 1697 -> minecraft.setScreen(new OwnBowScreen(null));
            case 1700 -> {
                expect(minecraft, minecraft.screen instanceof OwnBowScreen, "the page of one's own bow did not open");
                if (minecraft.screen instanceof OwnBowScreen page) {
                    page.draw(OWN_BOW);
                    page.open(1);
                    page.resize(minecraft, page.width, page.height); // While nobody writes in its box.
                    page.make();
                }
            }
            case 1706 -> {
                expect(minecraft, soul.quincy().bow().equals(Optional.of(OWN_BOW)), "the bow made on its page never came back: " + soul.quincy().bow());
                shot(minecraft, "own_bow");
                if (minecraft.screen instanceof OwnBowScreen page) {
                    page.open(3);
                    page.pick(15);
                    expect(minecraft, page.design().look().bow() == ClosetScreen.COLOURS[15], "the bow took no colour");
                }
            }
            case 1710 -> {
                minecraft.setScreen(null);
                look(minecraft, player.getEyePosition().add(0.0, 10.0, -10.0));
            }
            case 1713 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case 1724 -> {
                expect(minecraft, OwnBowArt.drew(OWN_BOW.look()), "the bow was not in the hand that did its move");
                shot(minecraft, "own_bow_move");
            }
            // The arts past the third tier, still facing north with the Cross in hand.
            case 1730 -> {
                command(minecraft, "bleach quincy @s glove mastered");
                command(minecraft, "bleach quincy @s reishi 200");
                command(minecraft, "difficulty easy");
                command(minecraft, "tp @s ~ ~ ~ 180 0");
            }
            // A full draw in the mastered glove, into the sky again, looses two flank arrows beside the shot.
            case 1752 -> look(minecraft, player.getEyePosition().add(0.0, 10.0, -10.0));
            case 1754 -> minecraft.options.keyUse.setDown(true);
            case 1776 -> {
                expect(minecraft, OwnBowArt.drew(OWN_BOW.look()), "a bow of its own is not the one that is drawn");
                shot(minecraft, "own_bow_drawn");
            }
            case 1778 -> minecraft.options.keyUse.setDown(false);
            case 1783 -> {
                HeiligPfeil own = nearest(minecraft, HeiligPfeil.class, 48.0, arrow -> arrow.ownArrow() == OWN_BOW.look().arrow());
                expect(minecraft, own != null, "its arrows are not its own");
                BleachNetwork.requestOwnBow(Optional.empty());
            }
            case 1789 -> expect(minecraft, soul.quincy().bow().isEmpty(), "its own bow was not let go");
            // Two taps of the Quincy Form key, well within three seconds, tear the glove. They are
            // more than the server's five-tick debounce apart, with room for a slow tick between.
            case 1790, 1806 -> BleachNetwork.requestQuincyKey(QuincyKey.FORM);
            // Drawn past Letzt Stil's short draw and the charge after it, for a Letzt Pfeil.
            case 1835 -> minecraft.options.keyUse.setDown(true);
            case 1890 -> minecraft.options.keyUse.setDown(false);
            case 1915 -> command(minecraft, "bleach quincy @s letzt seal");
            case 1940 -> minecraft.options.keyUse.setDown(true);
            case 1948 -> expect(minecraft, !player.isUsingItem(), "a sealed Quincy drew the Heilig Bogen");
            case 1949 -> minecraft.options.keyUse.setDown(false);
            case 1955 -> command(minecraft, "bleach quincy @s letzt restore");
            // Ginrei Kojaku streams while held; the Quincy Form key mid-draw calls down Licht Regen.
            case 1980 -> minecraft.options.keyUse.setDown(true);
            case 1990 -> shot(minecraft, "ginrei_kojaku");
            case 2035 -> BleachNetwork.requestQuincyKey(QuincyKey.FORM);
            case 2100 -> minecraft.options.keyUse.setDown(false);
            case 2105 -> command(minecraft, "item replace entity @s weapon.mainhand with bleach:seele_schneider 4");
            // A Seele Schneider in the offhand is fired in place of the stream, down at the ground ahead.
            case 2135 -> {
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:quincy_cross");
                command(minecraft, "item replace entity @s weapon.offhand with bleach:seele_schneider 4");
            }
            case 2137 -> look(minecraft, player.getEyePosition().add(0.0, -2.0, -6.0));
            case 2139 -> minecraft.options.keyUse.setDown(true);
            case 2161 -> minecraft.options.keyUse.setDown(false);
            case 2190 -> {
                command(minecraft, "item replace entity @s weapon.offhand with minecraft:air");
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:ginto 8");
                command(minecraft, "bleach quincy @s ginto wolke");
            }
            case 2193 -> minecraft.options.keyUse.setDown(true);
            case 2195 -> minecraft.options.keyUse.setDown(false);
            case 2220 -> {
                command(minecraft, "bleach quincy @s ginto heizen");
                command(minecraft, "summon bleach:spider_hollow ~ ~ ~-6 " + STILL);
            }
            case 2236 -> {
                subject = nearest(minecraft, SpiderHollow.class, SUMMONED_RANGE,
                        spider -> spider.isAlive() && isSpiderHollow(spider));
                expect(minecraft, subject != null, "the Spider Hollow for Heizen never reached the client");
                if (subject != null) {
                    look(minecraft, subject.getBoundingBox().getCenter());
                }
            }
            // The Gintō cooldown from the Wolke ended at about 2233.
            case 2240 -> minecraft.options.keyUse.setDown(true);
            case 2242 -> minecraft.options.keyUse.setDown(false);
            case 2295 -> {
                command(minecraft, "kill @e[type=#bleach:hollows]");
                command(minecraft, "bleach quincy @s training 50000");
                command(minecraft, "bleach quincy @s reishi 200");
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:quincy_cross");
            }
            case 2300 -> BleachNetwork.requestQuincyKey(QuincyKey.FORM);
            // Vollständig's flight, taken up as a player takes up creative flight, and climbed with jump.
            case 2325 -> {
                flightFrom = player.getY();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                minecraft.options.keyJump.setDown(true);
            }
            case 2360 -> minecraft.options.keyJump.setDown(false);
            // Sklaverei on and off again, ten ticks before the press that ends Vollständig.
            case 2380, 2400 -> BleachNetwork.requestQuincyKey(QuincyKey.FORM_SNEAK);
            // Let go in the air: the landing that follows must not hurt.
            case 2410 -> {
                healthBefore = player.getHealth();
                BleachNetwork.requestQuincyKey(QuincyKey.FORM);
            }
            case 2490 -> minecraft.setScreen(new SoulStatsScreen());
            case 2495 -> shot(minecraft, "stats_quincy_arts");
            case 2510 -> minecraft.setScreen(null);
            // The Quincy in the world: the Elder and the Hunter, summoned to stand still to the north.
            case 2530 -> {
                command(minecraft, "kill @e[type=#bleach:hollows]");
                command(minecraft, "effect clear @s");
                command(minecraft, "bleach reiryoku @s 200 200");
                command(minecraft, "bleach quincy @s reishi 200");
                command(minecraft, "tp @s ~ ~ ~ 180 0");
                command(minecraft, "summon bleach:quincy_elder ~ ~ ~-3 " + STILL);
            }
            case 2531 -> command(minecraft, "summon bleach:quincy_hunter ~3 ~ ~-3 " + STILL);
            case 2562 -> {
                shot(minecraft, "quincy_npcs");
                subject = nearest(minecraft, QuincyElder.class, 8.0, LivingEntity::isAlive);
                expect(minecraft, subject != null, "the summoned Quincy Elder never reached the client");
                if (subject != null) {
                    minecraft.gameMode.interact(player, subject, InteractionHand.MAIN_HAND);
                }
            }
            case 2586 -> {
                shot(minecraft, "elder_dialogue");
                if (subject != null) {
                    BleachNetwork.requestNpcAction(subject.getId(), NpcAction.RANSOTENGAI);
                }
                minecraft.setScreen(null);
            }
            // The real key: in the trial, the threads are woven with no wait.
            case 2612 -> BleachNetwork.requestQuincyKey(QuincyKey.FORM_SNEAK);
            case 2780 -> {
                subject = nearest(minecraft, QuincyHunter.class, 8.0, LivingEntity::isAlive);
                expect(minecraft, subject != null, "the summoned Quincy Hunter never reached the client");
                if (subject != null) {
                    minecraft.gameMode.interact(player, subject, InteractionHand.MAIN_HAND);
                }
            }
            case 2805 -> {
                command(minecraft, "item replace entity @s armor.head with bleach:wandenreich_cap");
                command(minecraft, "item replace entity @s armor.chest with bleach:wandenreich_coat");
                command(minecraft, "item replace entity @s armor.legs with bleach:wandenreich_trousers");
                command(minecraft, "item replace entity @s armor.feet with bleach:wandenreich_boots");
            }
            case 2822 -> command(minecraft, "setblock ~2 ~ ~ bleach:tailoring_table");
            case 2826 -> {
                BlockPos table = BlockPos.containing(player.getX() + 2.0, player.getY(), player.getZ());
                minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
            }
            case 2852 -> {
                expect(minecraft, minecraft.screen instanceof TailoringScreen tailoring && tailoring.page() == 1,
                        "the Tailoring Table has no second page");
                shot(minecraft, "tailoring_page_2");
            }
            case 2856 -> player.closeContainer();
            // Hollow Bait, by command: the instructor close by and the quiet game rule are passed over.
            case 2860 -> {
                command(minecraft, "kill @e[type=bleach:quincy_hunter]");
                command(minecraft, "kill @e[type=bleach:quincy_elder]");
                command(minecraft, "effect give @s minecraft:resistance 60 4 true");
                command(minecraft, "bleach bait @s start");
            }
            case 2892 -> command(minecraft, "bleach bait @s wave");
            case 3025 -> command(minecraft, "bleach bait @s finale");
            case 3085 -> {
                command(minecraft, "bleach bait @s stop");
                command(minecraft, "kill @e[type=#bleach:hollows]");
            }
            case 3145 -> {
                command(minecraft, "effect clear @s");
                command(minecraft, "bleach quincy @s ransotengai start");
            }
            // The real key again: a woven soul's press lets the threads go, with the collapse.
            case 3175 -> BleachNetwork.requestQuincyKey(QuincyKey.FORM_SNEAK);
            case 3205 -> minecraft.setScreen(new SoulStatsScreen());
            case 3210 -> shot(minecraft, "stats_quincy_world");
            case 3225 -> minecraft.setScreen(null);
            // The Hollow player. The Wandenreich uniform is still on, so the hide has to shed it.
            case 3245 -> {
                command(minecraft, "effect clear @s");
                command(minecraft, "bleach soul @s hollow");
            }
            case 3305 -> command(minecraft, "summon bleach:plus ~ ~ ~-2 " + STILL);
            // The real key, held on the Plus: it is seized, the jaw opens, and it is devoured.
            case 3325 -> {
                subject = nearest(minecraft, PlusSpirit.class, 4.0, LivingEntity::isAlive);
                expect(minecraft, subject != null, "the summoned Plus never reached the client");
                if (subject != null) {
                    look(minecraft, subject.getBoundingBox().getCenter());
                }
                HollowKeys.DEVOUR.setDown(true);
            }
            // Sneak with the key turns the Hollow sight off.
            case 3382 -> {
                HollowKeys.DEVOUR.setDown(false);
                minecraft.options.keyShift.setDown(true);
            }
            case 3384 -> HollowKeys.DEVOUR.setDown(true);
            case 3388 -> {
                HollowKeys.DEVOUR.setDown(false);
                minecraft.options.keyShift.setDown(false);
            }
            // Parts of the Hollows it might have devoured, by command: the Menos shots below show them worn.
            case 3390 -> {
                for (HollowMutation part : BODY_PARTS) {
                    command(minecraft, "bleach hollow @s part " + part.getSerializedName() + " grow");
                }
            }
            case 3410 -> minecraft.setScreen(new SoulStatsScreen());
            // The Body page, by the soul screen's own button.
            case 3414 -> {
                shot(minecraft, "stats_hollow");
                Button body = minecraft.screen instanceof SoulStatsScreen stats ? stats.bodyButton() : null;
                expect(minecraft, body != null, "the soul screen offered a Hollow no Body page");
                if (body != null) {
                    body.onPress();
                }
            }
            case 3418 -> shot(minecraft, "body_page");
            // A last look in first person, bare-handed: the claws and the edge of the mask.
            case 3420 -> {
                minecraft.setScreen(null);
                command(minecraft, "item replace entity @s weapon.mainhand with minecraft:air");
            }
            case 3422 -> minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            case 3432 -> shot(minecraft, "hollow_first_person");
            // The Menos Grande, by summon and standing still, so the shot is the same every run.
            case 3436 -> {
                command(minecraft, "effect give @s minecraft:resistance 30 4 true");
                command(minecraft, "tp @s ~ ~ ~ 180 -25");
                command(minecraft, "summon bleach:gillian ~ ~ ~-14 " + STILL);
                command(minecraft, "summon bleach:adjuchas ~5 ~ ~-7 " + STILL);
            }
            case 3490 -> shot(minecraft, "menos");
            // A Cero as a picture: it strikes nothing.
            case 3495 -> command(minecraft,
                    "summon bleach:cero_beam ~ ~1 ~-3 {Reach:[0f,0f,-30f],Radius:1.2f,Colour:14357535,Life:60}");
            case 3540 -> command(minecraft, "kill @e[type=#bleach:hollows]");
            // The player's own Menos forms, by command, in a space cleared for a Gillian's height.
            case 3548 -> {
                command(minecraft, "fill ~-3 ~ ~-3 ~3 ~12 ~3 air");
                command(minecraft, "bleach reiryoku @s 600 600");
                command(minecraft, "bleach tier @s hollow 2");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                command(minecraft, "tp @s ~ ~ ~ 0 0");
            }
            // The real key: held, the Cero gathers; let go at 35 of its 50 ticks, it fires at 70%.
            case 3690 -> HollowKeys.CERO.setDown(true);
            case 3725 -> HollowKeys.CERO.setDown(false);
            case 3745 -> command(minecraft, "bleach tier @s hollow 3");
            case 3775 -> command(minecraft, "bleach tier @s hollow 4");
            // A Hollow of its own, made on its page and worn, and let go again, so that what comes after looks as it always did.
            case 3778 -> minecraft.setScreen(new OwnHollowScreen(null));
            case 3781 -> {
                expect(minecraft, minecraft.screen instanceof OwnHollowScreen, "the page of one's own Hollow did not open");
                if (minecraft.screen instanceof OwnHollowScreen page) {
                    page.draw(OWN_HOLLOW);
                    page.open(1);
                    page.resize(minecraft, page.width, page.height); // While nobody writes in any of its boxes.
                    page.make();
                }
            }
            case 3787 -> {
                expect(minecraft, soul.hollow().design().equals(Optional.of(OWN_HOLLOW)) && OwnHollowArt.drew(OWN_HOLLOW.look()), "the Hollow made on its page never came back: " + soul.hollow().design());
                shot(minecraft, "own_hollow");
                if (minecraft.screen instanceof OwnHollowScreen page) {
                    page.open(5);
                    page.pick(15);
                    expect(minecraft, page.design().look().bone() == ClosetScreen.COLOURS[15], "the mask took no colour");
                }
            }
            case 3789 -> minecraft.setScreen(null);
            case 3794 -> {
                expect(minecraft, OwnHollowArt.drew(OWN_HOLLOW.look()), "a Hollow of its own is not worn");
                BleachNetwork.requestOwnHollow(Optional.empty());
            }
            case 3798 -> expect(minecraft, soul.hollow().design().isEmpty(), "its own Hollow was not let go");
            // The Vasto Lorde tears free by command, and is seen from in front: fragment, hole and blade.
            case 3800 -> {
                command(minecraft, "item replace entity @s weapon.mainhand with minecraft:air");
                command(minecraft, "bleach soul @s arrancar");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            // It wins the Sexta's seat, so its number is tattooed. The server's own task can overtake the command, which
            // goes as a packet, and then finds no Arrancar, so it is asked more than once: a seat already won stays so.
            case 3801, 3806, 3812, 3818 -> winSextaOnServer(minecraft);
            case 3832 -> minecraft.setScreen(new SoulStatsScreen());
            case 3836 -> shot(minecraft, "stats_arrancar");
            case 3838 -> minecraft.setScreen(null);
            // The real keys: Release calls out the Resurrección of the blade in hand, and Seal ends it.
            case 3840 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            case 3875 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.SEAL);
            // Sonído through the real flash step request, in a lane cleared south: further than a first Shunpo.
            case 3900 -> {
                command(minecraft, "fill ~-2 ~ ~1 ~2 ~3 ~24 air");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            // Seen from behind before the dash. A tattoo on the chest, hip or back is in this shot or in the arrancar
            // shot from in front; one on the left arm is edge-on to both, so for it these beats only prove it draws.
            case 3901 -> shot(minecraft, "arrancar_back");
            case 3902 -> {
                dashFrom = player.position();
                BleachNetwork.requestFlashStep(1.0F, 0.0F);
            }
            // Pesquisa through the real Devour key: a Plus stands still behind a stone wall, and the pulse marks it.
            case 3920 -> {
                command(minecraft, "fill ~-2 ~ ~3 ~2 ~3 ~3 stone");
                command(minecraft, "summon bleach:plus ~ ~ ~6 " + STILL);
            }
            case 3925 -> HollowKeys.DEVOUR.setDown(true);
            case 3950 -> HollowKeys.DEVOUR.setDown(false);
            case 3975 -> command(minecraft, "kill @e[type=bleach:plus]");
            // The Gran Rey Cero through the real keys: seated since 3801, strong enough to pay by command,
            // sneaking, the Cero key held until it fires itself.
            case 3990 -> {
                command(minecraft, "bleach reiryoku @s 2000 2000");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                minecraft.options.keyShift.setDown(true);
            }
            case 3994 -> HollowKeys.CERO.setDown(true);
            case 4020 -> {
                HollowKeys.CERO.setDown(false);
                minecraft.options.keyShift.setDown(false);
            }
            // Negación by command: a summoned light, mounted, rises; sneaking leaves it.
            case 4040 -> command(minecraft, "summon bleach:negacion ~ ~ ~");
            case 4042 -> {
                negacionFrom = player.position();
                command(minecraft, "ride @s mount @e[type=bleach:negacion,limit=1,sort=nearest]");
            }
            case 4095 -> minecraft.options.keyShift.setDown(true);
            case 4099 -> minecraft.options.keyShift.setDown(false);
            // The white uniform by command, seen from in front: jacket and sash, hakama, zōri over black tabi.
            case 4120 -> {
                command(minecraft, "item replace entity @s armor.chest with bleach:arrancar_jacket");
                command(minecraft, "item replace entity @s armor.legs with bleach:arrancar_hakama");
                command(minecraft, "item replace entity @s armor.feet with bleach:arrancar_zori");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            // Arrancar NPCs by command, seen from behind: a bare-chested Privaron Espada and a Número in the whole
            // uniform stand still facing the player, either side of its body so it hides neither, where the stone
            // wall of the Pesquisa beat is cleared away.
            case 4150 -> {
                command(minecraft, "fill ~-2 ~ ~1 ~2 ~3 ~6 air");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                command(minecraft, "summon bleach:arrancar ~-2 ~ ~4 " + PRIVARON_NPC);
                command(minecraft, "summon bleach:arrancar ~2 ~ ~4 " + NUMERO_NPC);
            }
            // A Caja Negación by command: summoned beside the player, it closes on the Número mounted in it and hides
            // it, and lets it out when killed.
            case 4185 -> command(minecraft, "summon bleach:caja_negacion ~2 ~ ~4");
            case 4187 -> command(minecraft, "ride @e[type=bleach:arrancar,limit=1,nbt={Rank:{numero:34}}] mount "
                    + "@e[type=bleach:caja_negacion,limit=1,sort=nearest]");
            case 4222 -> command(minecraft, "kill @e[type=bleach:caja_negacion]");
            // Then the player itself, in first person: sneaking does not get it out, and the kill lets it go.
            case 4237 -> {
                command(minecraft, "summon bleach:caja_negacion ~ ~ ~");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 4239 -> command(minecraft, "ride @s mount @e[type=bleach:caja_negacion,limit=1,sort=nearest]");
            case 4268 -> minecraft.options.keyShift.setDown(true);
            case 4272 -> minecraft.options.keyShift.setDown(false);
            case 4280 -> {
                if (!(player.getVehicle() instanceof CajaNegacion)) {
                    fail(minecraft, "sneaking let the player out of the Caja Negación");
                }
            }
            case 4281 -> command(minecraft, "kill @e[type=bleach:caja_negacion]");
            // A Shinigami again by command, facing south and seen from behind, its blade in hand: the forced fight
            // roots its Hollow, readies it and brings it out ahead of the player, and the command's win beats it.
            case 4300 -> {
                command(minecraft, "kill @e[type=bleach:arrancar]");
                command(minecraft, "bleach soul @s shinigami");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "effect clear @s");
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:asauchi");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 4305 -> command(minecraft, "bleach visored @s duel");
            case 4315 -> command(minecraft, "bleach visored @s subdue");
            // The Visored's mask by command, seen from in front; it would last past the end, so only the key takes it
            // off. Then in first person, inside the mask's edge, and the real Hollow Mask key, held for two ticks.
            case 4342 -> minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 4345 -> command(minecraft, "bleach visored @s mask");
            case 4370 -> minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            case 4390 -> ZanpakutoKeys.MASK.setDown(true);
            case 4392 -> ZanpakutoKeys.MASK.setDown(false);
            // The Visored's arts, seen from behind and looking up so neither carves anything. The reset makes the
            // blade's state certain after the run's many changes, and the fresh Asauchi in hand is bound to Zangetsu
            // again; the reiryoku comes after the name, so the name's growth does not matter. Ten minutes of masks
            // worn opens the masked Cero.
            case 4440 -> {
                command(minecraft, "bleach zanpakuto @s reset");
                command(minecraft, "bleach zanpakuto @s spirit bleach:zangetsu");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "bleach visored @s train 600");
                command(minecraft, "tp @s ~ ~ ~ 0 -30");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 4450 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            // Forced, so the wait from the key does not matter; at ten minutes trained it lasts 41 seconds, past the end.
            case 4465 -> command(minecraft, "bleach visored @s mask");
            // The real key: held, the masked Cero gathers; let go at 35 of its 50 ticks, it fires at 70%.
            case 4475 -> HollowKeys.CERO.setDown(true);
            case 4510 -> HollowKeys.CERO.setDown(false);
            // Held for a second, then let go: a black Getsuga Tenshō of two-thirds charge.
            case 4540 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case 4560 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_RELEASE);
            // As the soul screen key opens it: the Visored's state, its mask's time left and the masked Cero's key.
            case 4584 -> minecraft.setScreen(new SoulStatsScreen());
            case 4588 -> {
                expect(minecraft, minecraft.screen instanceof SoulStatsScreen && soul.shinigami().visored().masked()
                                && VisoredLogic.ceroUnlocked(soul),
                        "the soul screen was not open on the masked Visored with the masked Cero");
                shot(minecraft, "stats_visored");
            }
            case 4590 -> minecraft.setScreen(null);
            // The Hollow's hold, seen from in front: the reset takes the mask off and the Hollow away, so the Hollow
            // rooted again by command is not yet beaten, and it seizes the body by command with half a mask, for ten
            // seconds, past the key. The rooting's Nausea and Weakness are cleared first, so the shots are not blurred.
            // Then in first person, and the real Hollow Mask key, held for two ticks, tears the half mask off.
            case 4600 -> {
                command(minecraft, "bleach visored @s reset");
                command(minecraft, "bleach visored @s root");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 4605 -> command(minecraft, "effect clear @s");
            case 4610 -> command(minecraft, "bleach visored @s takeover");
            case 4645 -> minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            case 4670 -> ZanpakutoKeys.MASK.setDown(true);
            case 4672 -> ZanpakutoKeys.MASK.setDown(false);
            // Kidō by name, and Shakkahō and Sōkatsui by incantation, seen from behind and facing south. The run's Quincy
            // power is taken away first, since an awakened Quincy cannot use Kidō (by its tier alone: a reset would leave
            // the bloodline open, and the steps wait for it), and the Hollow too, so its voice never takes the action
            // bar. At Kidō 10 the soul knows Shō, Byakurai, Shakkahō and Sōkatsui, and Sai, Hainawa, Geki and Sekienton,
            // which come after every Hadō, and Kaidō after every Bakudō; having never chosen, it casts Shō first. The
            // villager stands tall enough for a level beam from the eyes to meet it.
            case 4700 -> {
                command(minecraft, "bleach tier @s quincy 0");
                command(minecraft, "bleach visored @s reset");
                command(minecraft, "bleach stat @s kido 10");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 4702 -> command(minecraft, "summon minecraft:villager ~ ~ ~4 {NoAI:1b,Silent:1b}");
            // The real Kidō key, held for two ticks: one press, which casts Shō.
            case 4710 -> KidoKeys.CAST.setDown(true);
            case 4712 -> KidoKeys.CAST.setDown(false);
            // Sneaking, the real key chooses the next spell, Byakurai, and casts nothing; then the key alone casts it.
            case 4735 -> minecraft.options.keyShift.setDown(true);
            case 4738 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 4740 -> KidoKeys.CAST.setDown(false);
            case 4742 -> minecraft.options.keyShift.setDown(false);
            // At full strength, since it has no incantation: about 9 of the villager's 20, so it lives.
            case 4760 -> KidoKeys.CAST.setDown(true);
            case 4762 -> KidoKeys.CAST.setDown(false);
            // Sneaking again, the key chooses Shakkahō, and the server prints its incantation in the chat, to be read.
            case 4770 -> minecraft.options.keyShift.setDown(true);
            case 4773 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 4775 -> KidoKeys.CAST.setDown(false);
            case 4777 -> minecraft.options.keyShift.setDown(false);
            // Its romaji, sent whole through the real chat as a player types it: the server keeps it from the chat and
            // speaks it instead, and casts the spell 30 ticks on, at full strength, where the player then looks. The key
            // is never pressed on a spell with an incantation, whose cast by name may misfire.
            case 4790 -> chant(minecraft, KidoSpell.SHAKKAHO, 0);
            // Shakkahō's 15 or so killed the first villager, so a fresh one stands for Sōkatsui.
            case 4870 -> command(minecraft, "summon minecraft:villager ~ ~ ~4 {NoAI:1b,Silent:1b}");
            // Sōkatsui in the mod's own English, its second incantation. Shakkahō's cooldown let the hands go about 4851.
            case 4880 -> chant(minecraft, KidoSpell.SOKATSUI, 1);
            // Tenran by the key, then Raikōhō gathered with the key held, seen from behind and facing south. The
            // villagers about are killed first, so a hurt one can only be the fresh one Tenran struck, and with them every
            // creature near, as before each beat whose shot must meet its villager: an animal of the flat world strays
            // into its way, and a Plus an earlier villager left bumps the player off its line. A villager leaves its Plus a
            // tick after it dies, so the last one's goes 4 ticks on. Kidō 18 teaches Tenran, and the reiryoku is filled
            // again.
            case 4960 -> {
                command(minecraft, "kill @e[type=!minecraft:player,distance=..64]");
                command(minecraft, "bleach stat @s kido 18");
                command(minecraft, "bleach reiryoku @s 800 800");
            }
            case 4962 -> command(minecraft, "summon minecraft:villager ~ ~ ~4 {NoAI:1b,Silent:1b}");
            case 4964 -> command(minecraft, "kill @e[type=bleach:plus,distance=..64]");
            // Sneaking, the real key chooses twice: Sōkatsui after Shakkahō, still chosen as a chant chooses nothing, then
            // Tenran.
            case 4965 -> minecraft.options.keyShift.setDown(true);
            case 4968 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 4970 -> KidoKeys.CAST.setDown(false);
            case 4972 -> KidoKeys.CAST.setDown(true);
            case 4974 -> KidoKeys.CAST.setDown(false);
            case 4976 -> minecraft.options.keyShift.setDown(false);
            // The key alone casts Tenran at once, at full strength, as it has no incantation; its let-go finds nothing
            // gathering, so it does nothing.
            case 4990 -> KidoKeys.CAST.setDown(true);
            case 4992 -> KidoKeys.CAST.setDown(false);
            // At Kidō 42 Raikōhō cast by name never misfires, so no beat is left to chance. Sneaking, the key chooses it.
            case 5020 -> command(minecraft, "bleach stat @s kido 42");
            case 5022 -> minecraft.options.keyShift.setDown(true);
            case 5025 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5027 -> KidoKeys.CAST.setDown(false);
            case 5029 -> minecraft.options.keyShift.setDown(false);
            // The real key, held: one press, and Raikōhō gathers in the palm for a second and goes off by itself, about
            // 5080. The let-go comes only after the bolt's window has closed, so the bolt cannot be the let-go's.
            case 5060 -> KidoKeys.CAST.setDown(true);
            case 5106 -> KidoKeys.CAST.setDown(false);
            // Sai, then Hainawa, by the key at a villager: each trace must stop at it. Raikōhō's bolt may have killed the
            // last villager, and any left are killed with every creature near, so a fresh one stands alone four blocks
            // south; the reiryoku is filled again.
            case 5120 -> {
                command(minecraft, "kill @e[type=!minecraft:player,distance=..64]");
                command(minecraft, "bleach reiryoku @s 800 800");
            }
            case 5122 -> command(minecraft, "summon minecraft:villager ~ ~ ~4 {NoAI:1b,Silent:1b}");
            case 5124 -> command(minecraft, "kill @e[type=bleach:plus,distance=..64]");
            // Sneaking, the real key chooses Sai, the first Bakudō, after Raikōhō, the last Hadō: choosing waits for no
            // cooldown.
            case 5130 -> minecraft.options.keyShift.setDown(true);
            case 5133 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5135 -> KidoKeys.CAST.setDown(false);
            case 5137 -> minecraft.options.keyShift.setDown(false);
            // Raikōhō's cooldown lets the hands go about 5180. The key alone casts Sai at once, at full strength, as it has
            // no incantation, and its let-go finds nothing gathering. A villager's 20 binds for the whole 3 seconds.
            case 5190 -> KidoKeys.CAST.setDown(true);
            case 5192 -> KidoKeys.CAST.setDown(false);
            // The motes at the bound villager's wrists, for a person to look at: a mob's effects never reach a client.
            case 5199 -> shot(minecraft, "kido_sai_bound");
            // Sneaking, the key chooses Hainawa, the next Bakudō.
            case 5202 -> minecraft.options.keyShift.setDown(true);
            case 5205 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5207 -> KidoKeys.CAST.setDown(false);
            case 5209 -> minecraft.options.keyShift.setDown(false);
            // Sai's cooldown let the hands go about 5221. The villager is wary of Sai now, but not of Hainawa.
            case 5228 -> KidoKeys.CAST.setDown(true);
            case 5230 -> KidoKeys.CAST.setDown(false);
            // The yellow ring at the held villager's waist.
            case 5240 -> shot(minecraft, "kido_hainawa_held");
            // Geki, then Rikujōkōrō, by incantation at a villager: each binds the arms and holds the body at once, and its
            // trace must stop at it. The held villager is killed, as Hainawa's longer hold would keep Geki's shorter one
            // from landing, with every creature near, and a fresh one stands alone four blocks south; the reiryoku is
            // filled again.
            case 5262 -> {
                command(minecraft, "kill @e[type=!minecraft:player,distance=..64]");
                command(minecraft, "bleach reiryoku @s 800 800");
            }
            case 5264 -> command(minecraft, "summon minecraft:villager ~ ~ ~4 {NoAI:1b,Silent:1b}");
            case 5266 -> command(minecraft, "kill @e[type=bleach:plus,distance=..64]");
            // Sneaking, the key chooses Geki, the Bakudō after Hainawa, and the server prints its incantation in the chat.
            case 5270 -> minecraft.options.keyShift.setDown(true);
            case 5273 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5275 -> KidoKeys.CAST.setDown(false);
            case 5277 -> minecraft.options.keyShift.setDown(false);
            // Its romaji, sent whole through the real chat. Hainawa's cooldown let the hands go about 5270, so it goes off
            // 30 ticks after it is heard, about 5321, at full strength, where the player then looks.
            case 5290 -> chant(minecraft, KidoSpell.GEKI, 0);
            // The red glow about the bound and held villager, for a person to look at.
            case 5326 -> shot(minecraft, "kido_geki_bound");
            // Sneaking, the key chooses Sekienton, the Bakudō after Geki, and prints nothing: it has none to print.
            // Choosing waits for no cooldown.
            case 5335 -> minecraft.options.keyShift.setDown(true);
            case 5338 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5340 -> KidoKeys.CAST.setDown(false);
            case 5342 -> minecraft.options.keyShift.setDown(false);
            // Rikujōkōrō's romaji, heard though Sekienton is chosen: a chant is heard as the spell whose words it is.
            // Geki's cooldown lets the hands go about 5381, before the chant's 40 ticks are said, so it goes off about
            // 5396. Geki's hold has ended by then, and the villager is wary of Geki but not of Rikujōkōrō.
            case 5355 -> chant(minecraft, KidoSpell.RIKUJOKORO, 0);
            // The six rods of light at the held villager's waist.
            case 5405 -> shot(minecraft, "kido_rikujokoro_held");
            // Sekienton by the key, still chosen, as a chant chooses nothing. Rikujōkōrō's cooldown lets the hands go
            // about 5516. Its red smoke stands where the player stands for 4 seconds, about 5611, and quickens the player
            // for 2, about 5571, but never blinds its own caster; the villager in it loses the player, which no client is
            // told.
            case 5530 -> KidoKeys.CAST.setDown(true);
            case 5532 -> KidoKeys.CAST.setDown(false);
            // Sneaking, the key chooses Enkōsen, the Bakudō after Sekienton: choosing waits for no cooldown.
            case 5570 -> minecraft.options.keyShift.setDown(true);
            case 5573 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5575 -> KidoKeys.CAST.setDown(false);
            case 5577 -> minecraft.options.keyShift.setDown(false);
            // Sekienton's cooldown lets the hands go about 5731. The key alone raises Enkōsen before the player for 3
            // seconds, about 5806, nearly 23 strong at 800 reiryoku and Kidō 42.
            case 5745 -> KidoKeys.CAST.setDown(true);
            case 5747 -> KidoKeys.CAST.setDown(false);
            // A blow of 4 from two blocks ahead, to the south the player has faced since 4700, which nothing has turned:
            // the shield takes it whole, so the hurt is refused, and the command says so in the chat. Coming from no
            // creature, it is not scaled by the difficulty, and the garb is cloth, so nothing else weighs it.
            case 5760 -> healthBefore = player.getHealth() + player.getAbsorptionAmount();
            case 5761 -> command(minecraft, "damage @s 4 minecraft:mob_attack at ^ ^ ^2");
            // The same from two blocks behind, where the shield does not face: it lands.
            case 5776 -> command(minecraft, "damage @s 4 minecraft:mob_attack at ^ ^ ^-2");
            // Sneaking, the key chooses Rikujōkōrō and then Dankū, the Bakudō after Enkōsen: choosing waits for no
            // cooldown.
            case 5810 -> minecraft.options.keyShift.setDown(true);
            case 5813 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5815 -> KidoKeys.CAST.setDown(false);
            case 5817 -> minecraft.options.keyShift.setDown(false);
            case 5830 -> minecraft.options.keyShift.setDown(true);
            case 5833 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 5835 -> KidoKeys.CAST.setDown(false);
            case 5837 -> minecraft.options.keyShift.setDown(false);
            // Enkōsen's cooldown lets the hands go about 5906. The key alone raises Dankū 2 blocks south of the player
            // for 6 seconds, about 6041, for 160 of the 520 or more reiryoku left.
            case 5920 -> KidoKeys.CAST.setDown(true);
            case 5922 -> KidoKeys.CAST.setDown(false);
            // Sneaking, the key chooses Kaidō, which comes after Dankū, the last Bakudō.
            case 6090 -> minecraft.options.keyShift.setDown(true);
            case 6093 -> {
                expect(minecraft, player.isShiftKeyDown(), "the sneak key never made the player sneak for the Kidō key");
                KidoKeys.CAST.setDown(true);
            }
            case 6095 -> KidoKeys.CAST.setDown(false);
            case 6097 -> minecraft.options.keyShift.setDown(false);
            // A fresh villager two blocks south, within Kaidō's reach of 3 from the eyes, hurt by half its health. Every
            // creature within 64 blocks but the player goes first, so the villager is the first one Kaidō meets: the
            // Pluses the earlier villagers left as they died, the flat world's animals (they come with its chunks even
            // without mob spawning) and, had 4960 left it, the wounded Shinigami from the start, which would leave about
            // 6262 with a farewell that takes the action bar from Kaidō's line. A villager leaves its Plus a tick after it
            // dies, so the last one's goes at 6104.
            case 6100 -> command(minecraft, "kill @e[type=!minecraft:player,distance=..64]");
            case 6102 -> command(minecraft, "summon minecraft:villager ~ ~ ~2 {NoAI:1b,Silent:1b}");
            case 6104 -> command(minecraft, "kill @e[type=bleach:plus,distance=..64]");
            case 6110 -> command(minecraft, "damage @e[type=minecraft:villager,limit=1,sort=nearest] 10 minecraft:generic");
            // Dankū's cooldown frees the hands about 6221. The key held heals the villager two hearts a second (Kidō 42):
            // about 6241, 6261 and 6281, whole by the third, which comes 24 ticks before the key is let go.
            case 6240 -> KidoKeys.CAST.setDown(true);
            case 6305 -> KidoKeys.CAST.setDown(false);
            // With no one in reach, Kaidō from Kidō 40 heals the player's own wounds at half the rate, one heart a second,
            // about 6351, 6371 and 6391, the third 24 ticks before the key is let go; natural regeneration is off
            // meanwhile, so only Kaidō heals. A generic blow with no attacker ignores armour and difficulty. Every creature
            // goes again first, the villager's Plus at 6324.
            case 6320 -> {
                command(minecraft, "kill @e[type=!minecraft:player,distance=..64]");
                command(minecraft, "gamerule naturalRegeneration false");
            }
            case 6324 -> command(minecraft, "kill @e[type=bleach:plus,distance=..64]");
            case 6325 -> command(minecraft, "damage @s 8 minecraft:generic");
            case 6335 -> healthBefore = player.getHealth();
            case 6350 -> KidoKeys.CAST.setDown(true);
            case 6415 -> KidoKeys.CAST.setDown(false);
            // Natural regeneration back, once the last window has closed.
            case 6425 -> command(minecraft, "gamerule naturalRegeneration true");
            // The Kidō page, from the soul screen's own button.
            case 6455 -> minecraft.setScreen(new SoulStatsScreen());
            case 6460 -> {
                Button kido = minecraft.screen instanceof SoulStatsScreen stats ? stats.kidoButton() : null;
                expect(minecraft, kido != null, "the soul screen offered a Shinigami of Kidō 42 no Kidō page");
                if (kido != null) {
                    kido.onPress();
                }
            }
            // A click on Sōkatsui's row as the last frame drew it, through the page's own hit test; the chat is cleared
            // so the incantation it prints is new.
            case 6490 -> {
                chatLines.clear();
                expect(minecraft, minecraft.screen instanceof KidoScreen page
                                && page.clickRow(KidoSpell.SOKATSUI.location()),
                        "the Kidō page drew no row for Sōkatsui to click");
            }
            // Sōkatsui marked: the window from 6493 passed by 6520, and the frames since show the synced choice.
            case 6525 -> shot(minecraft, "kido_page_chosen");
            // Soul Society's arrival chunks asked for well before the pass and the tp, without blocking the server (a
            // forceload generates on its thread): one CI run sent the player into chunks not yet made, and it fell into
            // the void.
            case 6526 -> holdArrival(minecraft, true);
            // Back to the soul screen, through the page's own Back button.
            case 6530 -> {
                Button back = minecraft.screen instanceof KidoScreen page ? page.backButton() : null;
                expect(minecraft, back != null, "the Kidō page had no Back button");
                if (back != null) {
                    back.onPress();
                }
            }
            case 6550 -> minecraft.setScreen(null);
            // To Soul Society by Senkaimon: facing south again, handed a Jigokuchō, and full for the gate's cost.
            case 6560 -> {
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                command(minecraft, "give @s bleach:hell_butterfly");
                command(minecraft, "bleach reiryoku @s 800 800");
            }
            // Pressed about 6601, the blade turns for 30 ticks and the gate opens on the server about 6631.
            case 6600 -> {
                expect(minecraft, TravelLogic.turnsKey(player, player.getMainHandItem()),
                        "the Shinigami holds no blade of its own");
                GateKeys.OPEN.setDown(true);
            }
            // Let go well after the gate opens (a late server only lengthens the hold), which the server ignores.
            case 6652 -> GateKeys.OPEN.setDown(false);
            // Faded in by now, its doors folded back.
            case 6650 -> shot(minecraft, "senkaimon");
            // Into the gate: 21 ticks inside pass it, about 6677, to the court.
            case 6655 -> command(minecraft, "tp @s ~ ~ ~2");
            // Where it stands in the gate, whose block the gate home brings it back to.
            case 6660 -> returnTo = player.position();
            // Across the lawn, at y 72 for any seed, facing the south wall 40 blocks off.
            case 6810 -> command(minecraft, LAWN_TP);
            // The wall's chunks have had a hundred ticks or more to be drawn since they reached the client.
            case 6990 -> shot(minecraft, "seireiheki");
            // To the Academy in Seireitei, two blocks inside its gate, facing its hall.
            case 7000 -> command(minecraft, String.format(Locale.ROOT, "tp @s %.1f %d %.1f 90 0",
                    SeireiteiPlan.ACADEMY_LANDING_X, SeireiteiPlan.ACADEMY_FLOOR_Y, SeireiteiPlan.ACADEMY_LANDING_Z));
            case 7095 -> shot(minecraft, "academy");
            // Back to the lawn, where the gate home opens.
            case 7100 -> command(minecraft, LAWN_TP);
            case 7190 -> holdArrival(minecraft, false);
            // The Hell Butterflies: one let out close by for its picture, and with mob spawning on for a moment, others that
            // come by themselves.
            case 7195 -> {
                command(minecraft, "gamerule doMobSpawning true");
                command(minecraft, "summon bleach:hell_butterfly ~1 ~1.5 ~3.5");
            }
            case 7206 -> shot(minecraft, "hell_butterfly");
            // Away with them, and facing south again for the gate home.
            case 7300 -> {
                command(minecraft, "gamerule doMobSpawning false");
                command(minecraft, "kill @e[type=bleach:hell_butterfly]");
                command(minecraft, LAWN_TP);
            }
            // Home by a gate opened in Soul Society. The first gate's wait of 600 server ticks from about 6631 has run
            // by about 7231, 89 ticks before the press, unless a stall cost the server ticks, which the clock then waits
            // out before the press; the gate opens about 7351, two blocks south.
            case 7310 -> command(minecraft, "bleach reiryoku @s 800 800");
            case GATE_HOME_PRESS_TICK -> GateKeys.OPEN.setDown(true);
            case 7368 -> GateKeys.OPEN.setDown(false);
            // Into it: it passes about 7392, to the bottom centre of the block the first gate was taken from.
            case 7370 -> command(minecraft, "tp @s ~ ~ ~2");
            // Through the Dangai by a third gate, with no Jigokuchō to guide it: a floor and room for the gate 2 blocks
            // south, whatever the earlier beats left there. The wait from the gate at about 7351 runs to about 7951, and
            // creative never waits or pays. The last action-bar line is still the turn's in Soul Society; it is
            // forgotten, so the window from 7508 needs a new one.
            case 7500 -> {
                command(minecraft, "clear @s bleach:hell_butterfly");
                command(minecraft, "fill ~-2 ~-1 ~1 ~2 ~-1 ~3 stone");
                command(minecraft, "fill ~-2 ~ ~1 ~2 ~3 ~3 air");
                command(minecraft, "gamemode creative");
                actionBar = null;
            }
            // Pressed about 7506, the blade turns for 30 ticks and the gate opens about 7536, two blocks south.
            case 7505 -> {
                expect(minecraft, TravelLogic.turnsKey(player, player.getMainHandItem()),
                        "the Shinigami holds no blade of its own for the third gate");
                GateKeys.OPEN.setDown(true);
            }
            case 7557 -> GateKeys.OPEN.setDown(false);
            // Survival again before it steps in, so the pass and the whole crossing run by survival's rules.
            case 7560 -> command(minecraft, "gamemode survival");
            // Into it, unguided now: 21 ticks inside pass it, about 7584, into the Dangai at its lane's start.
            case 7562 -> {
                command(minecraft, "tp @s ~ ~ ~2");
                thirdGateTpAt = System.nanoTime();
                MinecraftServer server = minecraft.getSingleplayerServer();
                thirdGateTpTick = server == null ? -1 : server.getTickCount();
            }
            // Down the lane, south, between its walls of Kōryū.
            case 7615 -> shot(minecraft, "dangai");
            // The lane's end asked for well before the tp, as Soul Society's arrival chunks were.
            case 7620 -> holdLane(minecraft, Mth.floor(player.getX()) >> 4, true);
            // A look back: 12 blocks down the lane, facing its start, so the whole face of the Kōtotsu met on entering
            // is in view. It sets out about 7784, after the player is out, so it waits against the rock all this time.
            case 7622 -> command(minecraft, "tp @s ~ ~ 12 180 0");
            case 7630 -> shot(minecraft, "kototsu");
            // Facing south again, for the tp near the lane's end, which keeps the rotation.
            case 7635 -> command(minecraft, "tp @s ~ ~ ~ 0 0");
            // Near the lane's end, in the same lane and on the same floor.
            case 7640 -> command(minecraft, String.format(Locale.ROOT, "tp @s ~ ~ %.1f", LANE_END_Z));
            // The last 1.5 blocks take 9 ticks from rest at a walk, 8 with Hohō 10: it crosses z 160 about 7654 and comes
            // out over the Rukongai. Coming out lets go of the key anyway, as the loading screen releases every key.
            case 7645 -> minecraft.options.keyUp.setDown(true);
            case 7665 -> minecraft.options.keyUp.setDown(false);
            // Then, as a soul that has passed on, it dies where it stands and wakes at a Rukongai home drawn for it as
            // it dies. Immediate respawn needs no click; the inventory is kept so the screenshot is the soul's own.
            case 7880 -> {
                command(minecraft, "bleach soul @s rukongai");
                command(minecraft, "gamerule keepInventory true");
                command(minecraft, "gamerule doImmediateRespawn true");
            }
            case 7885 -> {
                killed = player;
                diedAt = player.position();
                command(minecraft, "kill @s");
            }
            case 8205 -> shot(minecraft, "rukongai_home");
            // Then Hueco Mundo's five blocks in a row 3 blocks south of where the soul woke, seen through its own eyes
            // looking a little down: facing south, white sand at the row's west end is on the right and the bricks at its
            // east end on the left. A home is drawn by chance, so a floor of stone and a room cleared from the block before
            // the soul make the view the same whatever stands there: a slope, a trunk or tall grass. The hand and the HUD
            // are hidden, as the F1 key hides them, so whatever the right hand holds does not cover the white sand.
            case 8210 -> {
                holdLane(minecraft, heldLane, false);
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.options.hideGui = true;
                command(minecraft, "tp @s ~ ~ ~ 0 15");
                command(minecraft, "fill ~-3 ~-1 ~1 ~3 ~-1 ~4 minecraft:stone");
                command(minecraft, "fill ~-3 ~ ~1 ~3 ~2 ~4 minecraft:air");
                List<Block> blocks = huecoMundoBlocks();
                for (int i = 0; i < blocks.size(); i++) {
                    command(minecraft, String.format(Locale.ROOT, "setblock ~%d ~ ~3 %s", i - 2,
                            BuiltInRegistries.BLOCK.getKey(blocks.get(i))));
                }
                blocksAt = player.blockPosition();
            }
            // The shot reads the frame already drawn, so the HUD can come back at once for whatever follows.
            case 8230 -> {
                shot(minecraft, "hueco_mundo_blocks");
                minecraft.options.hideGui = false;
            }
            // Seireitei's chunk where the Garganta is torn, Hueco Mundo's arrival chunk and the Overworld's chunk home
            // asked for 150 ticks before the tp, as Soul Society's arrival chunks were, so all are made or loaded in the
            // background first.
            case 8235 -> {
                holdHuecoMundo(minecraft, true);
                // Day 4, whose new moon stands full over Hueco Mundo.
                command(minecraft, "time set 97000");
            }
            // To Seireitei's plateau, facing south, on a floor of stone in a room cleared for the tear, as an Arrancar (a
            // person's size, no soul hunger, drawing no Hollow), full for the tear's cost. The Rukongai's place line
            // names Seireitei within a second, before the key goes down.
            case 8385 -> {
                command(minecraft, "fill -2 71 192 2 71 198 minecraft:stone");
                command(minecraft, "fill -2 72 192 2 76 198 minecraft:air");
                command(minecraft, String.format(Locale.ROOT, "execute in %s run tp @s %.1f %d %.1f 0 0",
                        BleachWorlds.SOUL_SOCIETY.location(), HUECO_MUNDO_X, SeireiteiPlan.PLATEAU_Y, TEAR_FROM_Z));
                command(minecraft, "bleach soul @s arrancar");
                command(minecraft, "bleach reiryoku @s 800 800");
            }
            // Pressed about 8431, the air is torn at for 20 ticks and the Garganta opens on the server about 8451, 1.8
            // blocks south, at (0.5, 72, 195.5).
            case 8430 -> GateKeys.OPEN.setDown(true);
            // Let go well after it opens, which the server ignores.
            case 8470 -> GateKeys.OPEN.setDown(false);
            // Into it: 11 ticks inside pass it, about 8486, into Hueco Mundo at the same x and z, beyond the radius a soul
            // is pushed out to past Las Noches' wall: onto Las Noches' level ground at y 96 for any seed, 4.5 blocks
            // inside its edge.
            case GARGANTA_STEP_IN_TICK -> command(minecraft, String.format(Locale.ROOT, "tp @s %.1f %d %.1f", HUECO_MUNDO_X,
                    SeireiteiPlan.PLATEAU_Y, HUECO_MUNDO_Z));
            // Facing south over the slope to the dunes, whatever rotation the landing kept. The centre's 9 by 9 chunks are
            // held from now, so they are made with Las Noches' shell and halls and lit in the 200 ticks before the court.
            case 8520 -> {
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                holdCentre(minecraft, true);
            }
            // The slope and the dunes beyond have had a hundred and eighty ticks or more to reach the client and be
            // drawn. The hand and the HUD are hidden for the shot, as in the blocks beat, so the held item covers none of
            // the plain.
            // "Into Hueco Mundo", granted on arrival about 8486, is the one advancement new since the soul became an
            // Arrancar. Its toast is long gone, but toasts are cleared anyway: hiding the GUI only stops them being drawn,
            // and one still queued would show again once the GUI returns.
            case 8665 -> {
                minecraft.getToasts().clear();
                minecraft.options.hideGui = true;
            }
            case 8670 -> {
                shot(minecraft, "hueco_mundo");
                minecraft.options.hideGui = false;
            }
            // Looking straight up from the player's own eyes at the moon overhead, full here as the Overworld's is new.
            // The hand and the HUD are hidden for the shot again, so the held item covers none of the sky.
            case 8675 -> command(minecraft, "tp @s ~ ~ ~ 0 -90");
            case 8685 -> minecraft.options.hideGui = true;
            case 8690 -> {
                shot(minecraft, "hueco_mundo_moon");
                minecraft.options.hideGui = false;
            }
            // Out on the sand the halls' dimmest light is still the night's, warm.
            case 8692 -> {
                int[] lit = lightmapCell(minecraft);
                expect(minecraft, HuecoMundoEffects.tint(1.0F) == 0.0F && lit[0] - lit[2] >= 20,
                        "on Hueco Mundo's sand the light is not the night's (tint " + HuecoMundoEffects.tint(1.0F)
                                + ", the lightmap's cell " + Arrays.toString(lit) + ")");
            }
            // Into Las Noches' court, facing west along the floor to the lining, level, in first person since 8210.
            case 8693 -> command(minecraft, String.format(Locale.ROOT, "tp @s %.1f %d %.1f 90 0", COURT.x,
                    HuecoMundoPlan.LEVEL_Y, COURT.z));
            case 8712 -> {
                minecraft.getToasts().clear();
                minecraft.options.hideGui = true;
            }
            // 8720 is held (skyHeld) until the court is drawn under the dome's sky; then a look up at the lit ceiling.
            case 8780 -> command(minecraft, "tp @s ~ ~ ~ 90 -30");
            case 8790 -> {
                shot(minecraft, "las_noches_sky");
                minecraft.options.hideGui = false;
            }
            // Back to the level ground for the tear home; 8799 is held until it stands on the sand there.
            case 8792 -> command(minecraft, String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 0", HUECO_MUNDO_X,
                    HuecoMundoPlan.LEVEL_Y, HUECO_MUNDO_Z));
            // The tear home: facing south again, in creative, as the first tear's wait still runs and creative never
            // waits or pays. The last action-bar line is forgotten, so the window from 8812 needs a new one.
            case 8800 -> {
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                command(minecraft, "gamemode creative");
                actionBar = null;
            }
            // Pressed about 8811, the Garganta opens about 8831, 1.8 blocks south, at (0.5, 96, 197.3).
            case 8810 -> GateKeys.OPEN.setDown(true);
            case 8850 -> GateKeys.OPEN.setDown(false);
            // Six blocks back, still on the level ground, so the whole tear stands in view against the dunes. The hand
            // and the HUD are hidden for the shot, as in the blocks beat.
            case 8855 -> command(minecraft, String.format(Locale.ROOT, "tp @s ~ ~ ~-%.1f", RIFT_STEP_BACK));
            case 8860 -> minecraft.options.hideGui = true;
            case 8865 -> {
                shot(minecraft, "garganta_passage");
                minecraft.options.hideGui = false;
            }
            // Survival again before it steps in, so the pass runs by survival's rules.
            case 8867 -> command(minecraft, "gamemode survival");
            // Into it: 11 ticks inside pass it, about 8880, to the block the third gate was taken from.
            case 8869 -> command(minecraft, String.format(Locale.ROOT, "tp @s ~ ~ ~%.1f", RIFT_STEP_BACK + RIFT_AHEAD));
            // The bosses, home in the Overworld: a Shrieker summoned standing still in the air before the soul, facing it,
            // so the shot is the same every run. The air before the soul is cleared first, whatever stands there.
            case 8980 -> {
                command(minecraft, "tp @s ~ ~ ~ 180 -12");
                command(minecraft, "fill ~-3 ~ ~-12 ~3 ~7 ~-1 air");
                command(minecraft, "summon bleach:shrieker ~ ~3 ~-9 " + STILL);
            }
            // Its body, mask and spread wings, and its bar at the top of the screen.
            case 9020 -> shot(minecraft, "shrieker");
            case 9022 -> command(minecraft, "kill @e[type=bleach:shrieker]");
            // A second, standing still in the air nearer the soul, for its leeches and its ring (see checkBosses).
            case 9065 -> command(minecraft, "summon bleach:shrieker ~ ~3 ~-6 " + STILL);
            // Grand Fisher, standing still on the ground before the soul, facing it, in air cleared as for the Shrieker. It
            // grows its lure on its first tick, between it and the soul.
            case GRAND_FISHER_AT -> {
                command(minecraft, "tp @s ~ ~ ~ 180 -12");
                command(minecraft, "fill ~-3 ~ ~-12 ~3 ~7 ~-1 air");
                command(minecraft, "summon bleach:grand_fisher ~ ~ ~-9 " + STILL);
            }
            // Its body and mask, the girl crying before it on her stalk, and its bar at the top of the screen.
            case GRAND_FISHER_AT + 40 -> shot(minecraft, "grand_fisher");
            // The soul's blade cuts her stalk (see checkGrandFisher), and both are killed once it has withdrawn.
            case GRAND_FISHER_AT + 42 -> strikeLuresOnServer(minecraft);
            // The Gate of Hell, still at home: a Shinigami again, before a third Shrieker standing still in the air, which
            // its own Getsuga Tenshō cuts down on the server once it shows (see checkHellGate), in air cleared again.
            case HELL_GATE_AT -> {
                command(minecraft, "tp @s ~ ~ ~ 180 -12");
                command(minecraft, "fill ~-3 ~ ~-12 ~3 ~7 ~-1 air");
                command(minecraft, "bleach soul @s shinigami");
                command(minecraft, "bleach reiryoku @s 800 800");
            }
            case HELL_GATE_AT + 1 -> command(minecraft, "summon bleach:shrieker ~ ~3 ~-6 " + STILL);
            // Its lure laid alone on the ground before the soul, facing it, as its ambush lays her, in air cleared as
            // before: its body lies hidden in the ground.
            case GRAND_FISHER_AMBUSH_AT -> {
                command(minecraft, "tp @s ~ ~ ~ 180 -12");
                command(minecraft, "fill ~-3 ~ ~-12 ~3 ~7 ~-1 air");
                layLureOnServer(minecraft);
            }
            // The girl crying alone, with no stalk and no body.
            case GRAND_FISHER_AMBUSH_AT + 40 -> shot(minecraft, "grand_fisher_waiting");
            // The soul's blade on her brings her body bursting out of the ground beside her (see checkGrandFisher).
            case GRAND_FISHER_AMBUSH_AT + 42 -> strikeLuresOnServer(minecraft);
            // The body out of the ground, its bar at the top, and the girl on her stalk again; then both are killed.
            case GRAND_FISHER_AMBUSH_AT + 82 -> {
                shot(minecraft, "grand_fisher_burst");
                command(minecraft, "kill @e[type=bleach:grand_fisher]");
                command(minecraft, "kill @e[type=bleach:grand_fisher_lure]");
            }
            // A fresh Asauchi in hand bound to Zangetsu and named, its Bankai granted by command and reiryoku to spare,
            // looking up and away so the Getsuga Tenshō carves nothing, seen from the front, where its coat is drawn.
            case BANKAI_AT -> {
                command(minecraft, "clear @s bleach:asauchi");
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:asauchi");
                command(minecraft, "bleach zanpakuto @s reset");
                command(minecraft, "bleach zanpakuto @s spirit bleach:zangetsu");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "bleach zanpakuto @s bankai grant");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "tp @s ~ ~ ~ 180 -30");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            // Shikai, for good; then, once it has settled, Bankai.
            case BANKAI_AT + 5 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            case BANKAI_AT + 50 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            // Once more, if a slow server had not let the Shikai settle by the first call.
            case BANKAI_AT + 65 -> {
                if (ZanpakutoItem.blade(player.getMainHandItem()).stage() != ZanpakutoStage.BANKAI) {
                    BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
                }
            }
            // The coat, the slim black blade, and its name as the title.
            case BANKAI_AT + 80 -> shot(minecraft, "tensa_zangetsu");
            // Held for half a second, then let go: a black Getsuga Tenshō of a third of its charge.
            case BANKAI_AT + 81 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case BANKAI_AT + 91 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_RELEASE);
            case BANKAI_AT + 100 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.SEAL);
            // After the last window, nothing of the beat is left for one after it: no Bankai, no blade, the camera back.
            case BANKAI_AT + 119 -> {
                command(minecraft, "bleach zanpakuto @s bankai revoke");
                command(minecraft, "bleach zanpakuto @s reset");
                command(minecraft, "clear @s bleach:asauchi");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
            // Still where Tensa Zangetsu's beat stood: a fresh Asauchi in hand bound to Zabimaru and named, its Bankai
            // granted, looking north and a little up, in air cleared as before, seen from behind, where its pelt is drawn
            // and its serpent runs out ahead of it.
            case HIHIO_AT -> {
                command(minecraft, "clear @s bleach:asauchi");
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:asauchi");
                command(minecraft, "bleach zanpakuto @s reset");
                command(minecraft, "bleach zanpakuto @s spirit bleach:zabimaru");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "bleach zanpakuto @s bankai grant");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "tp @s ~ ~ ~ 180 -20");
                command(minecraft, "fill ~-3 ~ ~-12 ~3 ~7 ~-1 air");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            // Shikai; then, once it has settled, Bankai, and once more if a slow server had not let it settle.
            case HIHIO_AT + 5 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            case HIHIO_AT + 50 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            case HIHIO_AT + 65 -> {
                if (ZanpakutoItem.blade(player.getMainHandItem()).stage() != ZanpakutoStage.BANKAI) {
                    BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
                }
            }
            // The pelt, the great blade of bone, and its name as the title.
            case HIHIO_AT + 80 -> shot(minecraft, "hihio_zabimaru");
            // A blow at a golem hung eight blocks off brings out the serpent (see checkHihioZabimaru).
            case HIHIO_AT + 81 -> {
                serpentsDrawn = ZabimaruLashRenderer.serpentFrames();
                lashOnServer(minecraft);
            }
            // Hikotsu Taihō, gathered for half a second and let go. The gather is allowed while the lash's serpent
            // draws back (to +101), as it is meant to be: only a second lash waits for it.
            case HIHIO_AT + 86 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case HIHIO_AT + 96 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_RELEASE);
            case HIHIO_AT + 105 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.SEAL);
            // After the last window, nothing of the beat is left: no Bankai, no blade, no golem, the camera back.
            case HIHIO_AT + 119 -> {
                command(minecraft, "bleach zanpakuto @s bankai revoke");
                command(minecraft, "bleach zanpakuto @s reset");
                command(minecraft, "clear @s bleach:asauchi");
                command(minecraft, "kill @e[type=minecraft:iron_golem,tag=" + LASHED_TAG + "]");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
            // Bound to Zangetsu again and knowing his name, the soul turns north and draws him out by command, four blocks
            // before it and facing it, and looks at him a little down, from its eyes; he fights it, and resistance keeps
            // his blows off. Its reset sends him home, and the Asauchi its naming handed it goes after.
            case SPIRITS_AT -> {
                spiritsDrawn = ZangetsuSpiritRenderer.drawnFrames();
                command(minecraft, "bleach zanpakuto @s spirit bleach:zangetsu");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "effect give @s minecraft:resistance 30 4 true");
                command(minecraft, "tp @s ~ ~ ~ 180 10");
                command(minecraft, "bleach zanpakuto @s bankai spirit");
            }
            case SPIRITS_AT + 45 -> command(minecraft, "bleach zanpakuto @s reset");
            case SPIRITS_AT + 46 -> command(minecraft, "clear @s bleach:asauchi");
            // Then bound to Zabimaru and drawing it out the same way: the baboon four blocks off, the snake at its back.
            case SPIRITS_AT + 60 -> {
                spiritsDrawn = ZabimaruSpiritRenderer.drawnFrames();
                command(minecraft, "bleach zanpakuto @s spirit bleach:zabimaru");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "tp @s ~ ~ ~ 180 10");
                command(minecraft, "bleach zanpakuto @s bankai spirit");
            }
            case SPIRITS_AT + 105 -> command(minecraft, "bleach zanpakuto @s reset");
            case SPIRITS_AT + 106 -> command(minecraft, "clear @s bleach:asauchi");
            // After the last window, nothing of the beat is left for one after it: no resistance, the soul's eyes level,
            // its own view.
            case SPIRITS_AT + 119 -> {
                command(minecraft, "effect clear @s minecraft:resistance");
                command(minecraft, "tp @s ~ ~ ~ ~ 0");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
            // Bound to Zangetsu once more, its power full, the soul faces north and looks well down, and begins its Bankai
            // trial by command: his blades rise about it, and resistance keeps his blows off. Its reset sends him home,
            // which ends the trial, and the blades go with it.
            case BLADES_AT -> {
                bladesDrawn = TrialBladeRenderer.drawnFrames();
                command(minecraft, "bleach zanpakuto @s spirit bleach:zangetsu");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "effect give @s minecraft:resistance 30 4 true");
                command(minecraft, "tp @s ~ ~ ~ 180 35");
                command(minecraft, "bleach zanpakuto @s bankai trial");
            }
            case BLADES_AT + 60 -> command(minecraft, "bleach zanpakuto @s reset");
            // Then the Asauchi its naming handed it goes, and the resistance, and its eyes are level again.
            case BLADES_AT + 61 -> {
                command(minecraft, "clear @s bleach:asauchi");
                command(minecraft, "effect clear @s minecraft:resistance");
                command(minecraft, "tp @s ~ ~ ~ ~ 0");
            }
            // Bound to Zangetsu once more, its power full, the soul faces north and looks down, and sets a Tenshintai from
            // its off hand on the ground two blocks before it: the doll stands there, facing it. Its reset takes the doll
            // off its record, and the doll crumbles.
            case TENSHINTAI_AT -> {
                dollsDrawn = TenshintaiRenderer.drawnFrames();
                command(minecraft, "bleach zanpakuto @s spirit bleach:zangetsu");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "item replace entity @s weapon.offhand with bleach:tenshintai");
                command(minecraft, "tp @s ~ ~ ~ 180 35");
            }
            case TENSHINTAI_AT + 1 -> {
                BlockPos ground = player.blockPosition().north(2).below();
                minecraft.gameMode.useItemOn(player, InteractionHand.OFF_HAND,
                        new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false));
            }
            case TENSHINTAI_AT + 60 -> command(minecraft, "bleach zanpakuto @s reset");
            // Then the Asauchi its naming handed it goes, and any doll left in hand, and its eyes are level again.
            case TENSHINTAI_AT + 61 -> {
                command(minecraft, "clear @s bleach:asauchi");
                command(minecraft, "clear @s bleach:tenshintai");
                command(minecraft, "tp @s ~ ~ ~ ~ 0");
            }
            // Three Vasto Lorde, one of each look, plated, horned and crested from the soul's left, a Shinigami's eyes still
            // on the world, summoned standing still on the ground before the soul and facing it, in air cleared as for the
            // bosses before them; their bars show at the top of the screen.
            case VASTO_LORDE_AT -> {
                command(minecraft, "tp @s ~ ~ ~ 180 0");
                command(minecraft, "fill ~-3 ~ ~-8 ~3 ~4 ~-1 air");
                for (int look = 0; look < VastoLorde.LOOKS; look++) {
                    command(minecraft, "summon bleach:vasto_lorde ~" + (look - 1) * 2 + " ~ ~-5 "
                            + STILL.replace("}", ",Look:" + look + "}"));
                }
            }
            case VASTO_LORDE_AT + 40 -> shot(minecraft, "vasto_lorde");
            case VASTO_LORDE_AT + 42 -> command(minecraft, "kill @e[type=bleach:vasto_lorde]");
            // Runuganga, summoned still 12 blocks before the soul and facing it, in air cleared to his height; then a
            // bottle of water bursts on his head, and he is looked at again soaked.
            case RUNUGANGA_AT -> {
                command(minecraft, "fill ~-4 ~ ~-16 ~4 ~13 ~-1 air");
                command(minecraft, "summon bleach:runuganga ~ ~ ~-12 " + STILL);
            }
            case RUNUGANGA_AT + 40 -> shot(minecraft, "runuganga");
            case RUNUGANGA_AT + 41 -> command(minecraft, "summon minecraft:potion ~ ~13 ~-12 " + WATER_BOTTLE);
            case RUNUGANGA_AT + 72 -> shot(minecraft, "runuganga_wet");
            case RUNUGANGA_AT + 74 -> command(minecraft, "kill @e[type=bleach:runuganga]");
            // The line-up's steps are stepWindow's. For Grimmjow's arts the soul steps 4 blocks beyond its bodies, and the
            // one facing where it stood, released, looses his Garra de la Pantera south, away from the soul, on the server.
            case LINE_UP_AT + 41 -> command(minecraft, "tp @s ~ ~ ~" + ARTS_STAND_Z + " 0 0");
            case LINE_UP_AT + 42 -> {
                grimmjowDartsBefore = DartRenderer.drawnFrames();
                onServer(minecraft, grimmjowFacing, Grimmjow.class,
                        body -> body.garra(body.position().add(0.0, 1.0, 12.0)));
            }
            // Then he raises his hands for a Desgarrón, and rakes it south, the soul behind him out of it.
            case LINE_UP_AT + 44 -> onServer(minecraft, grimmjowFacing, Grimmjow.class, body -> body.raiseClaws(true));
            case LINE_UP_AT + 53 -> onServer(minecraft, grimmjowFacing, Grimmjow.class,
                    body -> body.desgarron(new Vec3(0.0, 0.0, 1.0)));
            // His darts in flight, a few blocks past him, before their 15 ticks are up, his blades gone, his hands raised.
            case LINE_UP_AT + 47 -> shot(minecraft, "grimmjow_arts");
            case LINE_UP_AT + 60 -> shot(minecraft, "grimmjow_behind");
            // The blades' beat, no row of the table, for no Espada sits in it. In the air Starrk's cleared, a row of armour
            // stands with a blade each; and the soul, bound to Senbonzakura, looking out over them.
            case PETALS_AT -> {
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:asauchi");
                command(minecraft, "bleach zanpakuto @s spirit bleach:senbonzakura");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s name");
                command(minecraft, "bleach reiryoku @s 800 800");
                command(minecraft, "tp @s ~ ~ ~ 180 -15");
                for (int model = SENBONZAKURA; model <= LAST_BLADE; model++) {
                    command(minecraft, "summon minecraft:armor_stand ~" + (model - (SENBONZAKURA + LAST_BLADE) / 2.0)
                            + " ~ ~-9 {ShowArms:1b,Tags:[\"bleach_smoke_blades\"],HandItems:[{id:\"bleach:asauchi\","
                            + "count:1,components:{\"minecraft:custom_model_data\":" + model + "}}]}");
                }
            }
            // Released; the petals held out over the row, and let go; sealed, the stands gone (see checkPetals).
            case PETALS_AT + 5 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            case PETALS_AT + 20 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            // As they fly home, Hyōrinmaru's dragon is loosed on the server from the soul's left, across the air before it.
            case PETALS_AT + 60 -> {
                BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_RELEASE);
                MinecraftServer server = minecraft.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(each -> IceDragon.loose(each.serverLevel(),
                        each, each.position().add(-8.0, 3.0, -10.0), new Vec3(1.0, 0.0, 0.0), 1.0F, 1)));
            }
            case PETALS_AT + 82 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.SEAL);
            case PETALS_AT + 83 -> command(minecraft, "kill @e[type=minecraft:armor_stand,tag=bleach_smoke_blades]");
            case PETALS_AT + 88 -> command(minecraft, "bleach zanpakuto @s reset");
            case PETALS_AT + 89 -> command(minecraft, "clear @s bleach:asauchi");
            // The same soul again, its Bankai granted, has Senbonzakura's spirit stand out before it, and then calls his
            // Bankai. This beat and the next have half a window each, the settle before a release over at once (see release).
            case KAGEYOSHI_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "senbonzakura", 10);
            }
            case KAGEYOSHI_AT + 22, SHIRAYUKI_AT + 26, KAMISHINI_AT + 22, KONJIKI_AT + 22, ZANKA_AT + 22,
                 KOJO_AT + 22, PLAY_AT + 22, DRAGON_AT + 22, GIANT_AT + 22, DOME_AT + 22, FLOWER_AT + 22, TROUPE_AT + 22, FISTS_AT + 22,
                 OWN_AT + 22 ->
                    command(minecraft, "kill @e[type=bleach:person_spirit]");
            case KAGEYOSHI_AT + 23, KAGEYOSHI_AT + 27, SHIRAYUKI_AT + 27, KAMISHINI_AT + 23, KAMISHINI_AT + 27,
                 KONJIKI_AT + 23, KONJIKI_AT + 27, ZANKA_AT + 23, ZANKA_AT + 27, KOJO_AT + 23, KOJO_AT + 27,
                 PLAY_AT + 23, PLAY_AT + 27, DRAGON_AT + 23, DRAGON_AT + 27, GIANT_AT + 23, GIANT_AT + 27,
                 DOME_AT + 23, DOME_AT + 27,
                 FLOWER_AT + 23, FLOWER_AT + 27,
                 TROUPE_AT + 23, TROUPE_AT + 27,
                 FISTS_AT + 23, FISTS_AT + 27,
                 OWN_AT + 23, OWN_AT + 27 ->
                    release(minecraft);
            // His two clouds, over the ground he looks at, as the rows of light still stand; the seal ends them.
            case KAGEYOSHI_AT + 36, KAMISHINI_AT + 36 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case KAGEYOSHI_AT + 51, SHIRAYUKI_AT + 81, KAMISHINI_AT + 51, KONJIKI_AT + 46, ZANKA_AT + 46,
                 KOJO_AT + 46, PLAY_AT + 46, DRAGON_AT + 46, GIANT_AT + 46, DOME_AT + 46, FLOWER_AT + 46, TROUPE_AT + 46, FISTS_AT + 46,
                 OWN_AT + 46 ->
                    BleachNetwork.requestZanpakutoKey(ZanpakutoKey.SEAL);
            case KAGEYOSHI_AT + 57, KAMISHINI_AT + 67, KONJIKI_AT + 57, ZANKA_AT + 57, KOJO_AT + 57,
                 PLAY_AT + 57, DRAGON_AT + 57, GIANT_AT + 57, DOME_AT + 57, FLOWER_AT + 57, TROUPE_AT + 57, FISTS_AT + 57, OWN_AT + 57 -> letGo(minecraft);
            case KAGEYOSHI_AT + 59, SHIRAYUKI_AT + 89, KAMISHINI_AT + 69, KONJIKI_AT + 59, ZANKA_AT + 59,
                 KOJO_AT + 59, PLAY_AT + 59, DRAGON_AT + 59, GIANT_AT + 59, DOME_AT + 59, FLOWER_AT + 59, TROUPE_AT + 59, FISTS_AT + 59,
                 OWN_AT + 59 ->
                    command(minecraft, "clear @s bleach:asauchi");
            // Hyōrinmaru himself hangs before the soul, in air cleared for him, and goes; his Bankai is seen from behind.
            case HYORINMARU_AT -> {
                spiritsDrawn = DragonSpiritRenderer.drawn;
                command(minecraft, "fill ~-4 ~ ~-7 ~4 ~8 ~-1 air");
                standOut(minecraft, "hyorinmaru", -25);
            }
            case HYORINMARU_AT + 26 -> command(minecraft, "kill @e[type=bleach:hyorinmaru_spirit]");
            case HYORINMARU_AT + 27 -> release(minecraft);
            case HYORINMARU_AT + 31 -> {
                release(minecraft);
                command(minecraft, "tp @s ~ ~ ~ 180 10");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case HYORINMARU_AT + 46 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.SEAL);
            case HYORINMARU_AT + 57, SHIRAYUKI_AT + 87 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                letGo(minecraft);
            }
            case HYORINMARU_AT + 59 -> command(minecraft, "clear @s bleach:asauchi");
            // Sode no Shirayuki stands before the soul, and goes; then her Bankai is seen from the front, robe and all, as
            // the lines of the white-out run out, and from behind as it falls.
            case SHIRAYUKI_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                coatsDrawn = BankaiCoatLayer.drawnFrames();
                standOut(minecraft, "sode_no_shirayuki", 10);
            }
            case SHIRAYUKI_AT + 31 -> {
                release(minecraft);
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case SHIRAYUKI_AT + 47 -> minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case SHIRAYUKI_AT + 80 -> shot(minecraft, "white_out");
            // Shinsō stands before the soul, and goes; then the soul runs his blade out in Bankai, and holds it there.
            case KAMISHINI_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "shinso", 0);
            }
            // Ashisogi Jizō stands before the soul, and goes; then the soul turns to see what his Bankai has up behind it.
            case KONJIKI_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "ashisogi_jizo", 0);
            }
            // Ryūjin Jakka stands before the soul, and goes; then the soul cuts with the burnt blade of his Bankai.
            case ZANKA_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "ryujin_jakka", 0);
            }
            case ZANKA_AT + 32 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            // Kazeshini stands before the soul, and goes; then it looks up at the black sun of his Bankai.
            case KOJO_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "kazeshini", 0);
            }
            case KOJO_AT + 31 -> command(minecraft, "tp @s ~ ~ ~ 180 -60");
            case KOJO_AT + 48 -> command(minecraft, "tp @s ~ ~ ~ 180 0");
            // Katen Kyōkotsu stands before the soul, and goes; its own two blades are ashen in her Bankai.
            case PLAY_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "katen_kyokotsu", 0);
            }
            // Hōzukimaru stands before the soul, and goes; then it whirls the great axe of his Bankai round itself.
            case DRAGON_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "hozukimaru", 0);
            }
            // Tenken stands before the soul, and goes; then the giant of his Bankai sweeps its sword over the soul's head.
            case GIANT_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "tenken", 0);
            }
            // Suzumushi stands before the soul, and goes; then the dome of his Bankai comes up over them.
            case DOME_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "suzumushi", 0);
            }
            // Sakanade stands before the soul, on her head, and goes; then the flower of its Bankai opens about it.
            case FLOWER_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "sakanade", 0);
            }
            // Kinshara stands before the soul and goes; then the dancers of its Bankai come out about it.
            case TROUPE_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "kinshara", 0);
            }
            // Tachikaze stands before the soul and goes; then its Bankai is on both his fists.
            case FISTS_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                standOut(minecraft, "tachikaze", 0);
            }
            // The soul's own likeness stands before it, the spirit of a sword it made up, and goes; then it has its Bankai's wings.
            case OWN_AT -> {
                spiritsDrawn = PersonSpiritRenderer.drawnFrames();
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:asauchi");
                command(minecraft, "bleach zanpakuto @s bond 1000");
                command(minecraft, "bleach zanpakuto @s own make {shape:\"feather\",guard:\"cross\",might:\"wings\"}");
                STANDS_OUT.forEach(each -> command(minecraft, each));
                command(minecraft, "tp @s ~ ~ ~ 180 0");
                command(minecraft, "bleach zanpakuto @s bankai spirit");
            }
            case OWN_AT + 30 -> minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case OWN_AT + 50 -> minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            case DRAGON_AT + 32, GIANT_AT + 32 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case KONJIKI_AT + 31 -> command(minecraft, "tp @s ~ ~ ~ 0 0");
            case KONJIKI_AT + 48 -> command(minecraft, "tp @s ~ ~ ~ 180 0");
            // A seat in the Gotei 13, on the soul screen that opens once the client knows of it, and given up again.
            case GOTEI_AT -> command(minecraft, "bleach gotei seat @s sixth 9");
            case GOTEI_AT + 10 -> {
                expect(minecraft, minecraft.screen instanceof SoulStatsScreen, "the soul screen of a member never opened");
                shot(minecraft, "stats_gotei");
            }
            case GOTEI_AT + 11 -> {
                minecraft.setScreen(null);
                command(minecraft, "bleach gotei leave @s");
            }
            // An officer of the Sixth Division stands before the soul, which feels what he is, answers it, and is gone.
            case OFFICER_AT -> command(minecraft, "summon bleach:division_officer ~ ~ ~-3 {Division:6}");
            case OFFICER_AT + 1 -> SenseKeys.SENSE.setDown(true);
            case OFFICER_AT + 15 -> SenseKeys.SENSE.setDown(false);
            case OFFICER_AT + 30 -> shot(minecraft, "officer_dialogue");
            case OFFICER_AT + 31, COMMANDER_AT + 19, WITNESSES_AT + 20 -> {
                minecraft.setScreen(null);
                command(minecraft, "kill @e[type=bleach:division_officer]");
            }
            // The Sixth's lieutenant in the Shihakushō's top, seen from the front in air cleared on its left: it looks that
            // way and its body follows only so far, so its left arm is towards the camera.
            case BADGE_AT -> {
                badgesDrawn = GoteiLayer.drawnFrames();
                chestBefore = BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.CHEST).getItem()).toString();
                command(minecraft, "bleach gotei seat @s sixth 2");
                command(minecraft, "item replace entity @s armor.chest with bleach:shihakusho_kosode");
                command(minecraft, "fill ~-5 ~ ~-1 ~-1 ~3 ~1 air");
                command(minecraft, "tp @s ~ ~ ~ ~-100 ~");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case BADGE_AT + 16 -> {
                shot(minecraft, "lieutenant_badge");
                command(minecraft, "bleach gotei leave @s");
            }
            case BADGE_AT + 28 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                command(minecraft, "tp @s ~ ~ ~ ~100 ~");
                command(minecraft, "item replace entity @s armor.chest with " + chestBefore);
            }
            // The Sixth's captain in the same top, from behind. A body that stands follows its head only so far, so this one
            // is still turned from the badge's beat, and is set straight before the shot of the number on its back.
            case HAORI_AT -> {
                haoriDrawn = GoteiLayer.haoriFrames();
                command(minecraft, "bleach gotei seat @s sixth 1");
                command(minecraft, "item replace entity @s armor.chest with bleach:shihakusho_kosode");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case HAORI_AT + 15 -> player.setYBodyRot(player.getYRot());
            case HAORI_AT + 18 -> {
                shot(minecraft, "captain_haori");
                command(minecraft, "bleach gotei leave @s");
            }
            case HAORI_AT + 32 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                command(minecraft, "item replace entity @s armor.chest with " + chestBefore);
            }
            // The Captain-Commander stands before the soul in his haori, answers it, and is gone.
            case COMMANDER_AT -> {
                haoriDrawn = GoteiLayer.haoriFrames();
                command(minecraft, "summon bleach:division_officer ~ ~ ~-3 {Person:1}");
            }
            case COMMANDER_AT + 18 -> shot(minecraft, "commander_dialogue");
            // The two who watch a captain's test, one after the other, as the client keeps only whom it drew last.
            case WITNESSES_AT -> command(minecraft, "summon bleach:division_officer ~-1 ~ ~-3 {Person:2}");
            case WITNESSES_AT + 10 -> command(minecraft, "summon bleach:division_officer ~1 ~ ~-3 {Person:3}");
            // A living Substitute with nothing on its chest leaves its body, seen from behind in the Shihakushō with the body at
            // its feet, and goes back in.
            case BODY_AT -> {
                garbDrawn = ShihakushoLayer.drawnFrames();
                command(minecraft, "item replace entity @s armor.chest with air");
                command(minecraft, "bleach soul @s human");
                command(minecraft, "bleach body @s leave");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case BODY_AT + 18 -> {
                shot(minecraft, "left_body");
                command(minecraft, "bleach body @s return");
            }
            case BODY_AT + 28 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                command(minecraft, "item replace entity @s armor.chest with " + chestBefore);
            }
            // The same soul, a Complete Fullbringer now, draws out the sword it cherishes, seen from behind in its armour of
            // bone, and seals it. It made its Fullbring up itself: the sword turns into a guitar.
            case FULLBRING_AT -> {
                suitsDrawn = CompleteFullbringLayer.drawnFrames();
                cherishSword(minecraft);
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case FULLBRING_AT + 2 -> BleachNetwork.requestOwnFullbring(Optional.of(OWN_FULLBRING));
            case FULLBRING_AT + 4 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
            case FULLBRING_AT + 13 -> BleachNetwork.requestZanpakutoKey(ZanpakutoKey.TECHNIQUE_PRESS);
            case FULLBRING_AT + 18 -> {
                expect(minecraft, ShareLogic.record(soul).readyAt() > minecraft.level.getGameTime(), "the move of its own Fullbring was not done: " + recentActionBar());
                expect(minecraft, soul.fullbring().design().equals(Optional.of(OWN_FULLBRING)) && OwnFullbringArt.drew(OWN_FULLBRING.look()),
                        "the sword drawn out does not look as its bearer made it up: " + soul.fullbring().design());
                shot(minecraft, "complete_fullbring");
                BleachNetwork.requestZanpakutoKey(ZanpakutoKey.SEAL);
                minecraft.setScreen(new OwnFullbringScreen(null));
            }
            case FULLBRING_AT + 23 -> {
                expect(minecraft, minecraft.screen instanceof OwnFullbringScreen page && page.design().equals(OWN_FULLBRING), "the page of one's own Fullbring does not show it");
                if (minecraft.screen instanceof OwnFullbringScreen page) {
                    page.open(1);
                }
            }
            case FULLBRING_AT + 25 -> shot(minecraft, "own_fullbring");
            case FULLBRING_AT + 27 -> minecraft.setScreen(null);
            case FULLBRING_AT + 29 -> minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            // A Shinigami sneaks and flash steps back from where it stood, and looks at the image it left there.
            case ADVANCED_AT -> {
                // Senka goes round whom the soul looks at, and a chicken of these plains once stood before the villager.
                command(minecraft, "kill @e[type=!minecraft:player,distance=..64]");
                command(minecraft, "bleach soul @s shinigami");
                command(minecraft, "bleach stat @s hoho 20");
                command(minecraft, "bleach reiryoku @s 200 200");
                command(minecraft, "tp @s ~ ~ ~ 180 0");
            }
            case ADVANCED_AT + 6 -> minecraft.options.keyShift.setDown(true);
            case ADVANCED_AT + 12 -> {
                dashFrom = player.position();
                BleachNetwork.requestFlashStep(-1.0F, 0.0F);
            }
            case ADVANCED_AT + 13 -> minecraft.options.keyShift.setDown(false);
            case ADVANCED_AT + 30 -> shot(minecraft, "utsusemi");
            // It steps round behind a villager that faces it, with the key, and looks at its back.
            case SENKA_AT -> {
                command(minecraft, "bleach stat @s zanjutsu 15");
                command(minecraft, "bleach reiryoku @s 200 200");
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:asauchi");
                command(minecraft, "execute at @s run summon villager ~ ~ ~-4 {NoAI:1b,Rotation:[0f,0f],"
                        + "attributes:[{id:\"minecraft:generic.max_health\",base:100}],Health:100f}");
                dashFrom = player.position();
            }
            case SENKA_AT + 12 -> KeyMapping.click(BleachClient.ADVANCED_ART_KEY.getKey());
            case SENKA_AT + 36 -> shot(minecraft, "senka");
            // It drops the blade and calls up Shunkō, seen from behind and then about its own arm, and lets it go.
            case SHUNKO_AT -> {
                command(minecraft, "bleach stat @s hakuda 25");
                command(minecraft, "bleach stat @s kido 15");
                command(minecraft, "bleach reiryoku @s 200 200");
                command(minecraft, "item replace entity @s weapon.mainhand with minecraft:air");
                command(minecraft, "tp @s ~ ~ ~ 0 0");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                boltsDrawn = ShunkoLayer.drawnFrames();
            }
            case SHUNKO_AT + 8, SHUNKO_AT + 34 -> KeyMapping.click(BleachClient.ADVANCED_ART_KEY.getKey());
            case SHUNKO_AT + 26 -> {
                shot(minecraft, "shunko");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case SHUNKO_AT + 33 -> shot(minecraft, "shunko_arm");
            // A Visored puts its mask on, its face seen near to, and wears each shape for six ticks; then a Hollow not yet
            // beaten forms half of one.
            case MASKS_AT -> {
                command(minecraft, "bleach visored @s reset");
                command(minecraft, "bleach visored @s subdue");
                command(minecraft, "bleach visored @s mask");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                minecraft.options.fov().set(30);
                minecraft.options.hideGui = true;
            }
            case HALF_MASK_AT -> {
                command(minecraft, "bleach visored @s reset");
                command(minecraft, "bleach visored @s root");
                command(minecraft, "effect clear @s");
                command(minecraft, "bleach visored @s shape " + VisoredMask.PHARAOH.getSerializedName());
                command(minecraft, "bleach visored @s takeover");
            }
            // Beaten, its Hollow comes out whole.
            case HALF_MASK_AT + 18 -> command(minecraft, "bleach visored @s reset");
            case WHOLE_AT -> {
                command(minecraft, "bleach visored @s subdue");
                command(minecraft, "bleach visored @s full enter");
            }
            case WHOLE_AT + 32 -> {
                command(minecraft, "bleach visored @s reset");
                minecraft.options.fov().set(70);
                minecraft.options.hideGui = false;
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case HELL_AT -> command(minecraft, "bleach hell @s enter");
            // One landing in some 150 has no level ground about it for the Gate called later to rise on.
            case HELL_AT + 61 -> {
                command(minecraft, "fill ~-6 ~-1 ~-2 ~6 ~-1 ~6 minecraft:blackstone");
                command(minecraft, "fill ~-6 ~ ~-2 ~6 ~7 ~6 minecraft:air");
            }
            case HELL_AT + 62 -> {
                for (Togabito.Kind kind : Togabito.Kind.values()) {
                    command(minecraft, "summon bleach:togabito ^" + (2 - 2 * kind.ordinal()) + " ^ ^4 {Kind:\"" + kind.key()
                            + "\",NoAI:1b,Rotation:[" + (player.getYRot() + 180.0F) + "f,0f]}");
                }
            }
            case HELL_AT + 100 -> {
                shot(minecraft, "hell");
                command(minecraft, "kill @e[type=bleach:togabito]");
                command(minecraft, "gamemode creative");
                command(minecraft, "summon bleach:kushanada ^ ^ ^14 {NoAI:1b,Rotation:[" + (player.getYRot() + 180.0F) + "f,0f]}");
            }
            // In creative no toll is owed: called for 30 ticks, the Gate of Hell rises about HELL_AT + 135, open 55 later.
            case HELL_AT + 104 -> GateKeys.OPEN.setDown(true);
            case HELL_AT + 145 -> {
                GateKeys.OPEN.setDown(false);
                command(minecraft, "item replace entity @s weapon.mainhand with bleach:chain_of_hell");
            }
            case HELL_AT + 209 -> minecraft.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            case WAR_AT -> {
                for (Soldat.Kind kind : Soldat.Kind.values()) {
                    command(minecraft, "summon bleach:soldat ^" + (1 - 2 * kind.ordinal()) + " ^ ^4 {Kind:\"" + kind.key()
                            + "\",NoAI:1b,Rotation:[" + (player.getYRot() + 180.0F) + "f,0f]}");
                }
                MinecraftServer server = minecraft.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(each -> BluePillar.raise(each.serverLevel(),
                        each.position().add(each.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(9.0)),
                        BluePillar.SMALL, List.of())));
            }
            case KNIGHTS_AT -> {
                command(minecraft, "kill @e[type=bleach:soldat]");
                List<EntityType<? extends Sternritter>> knights = ModEntities.allSternritter();
                for (int i = 0; i < knights.size(); i++) {
                    command(minecraft, "summon " + EntityType.getKey(knights.get(i)) + " ^" + (knights.size() - 1 - 2 * i)
                            + " ^ ^" + Math.max(4, knights.size()) + " {Released:1b,NoAI:1b,Rotation:[" + (player.getYRot() + 180.0F) + "f,0f]}");
                }
            }
            case SHADOW_AT -> command(minecraft, "bleach schatten @s enter");
            case SHADOW_AT + 66 -> {
                MinecraftServer server = minecraft.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(each -> ShadowPool.open(each.serverLevel(),
                        each.position().add(each.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(4.0)), 200)));
            }
            // The south gate's light, 3 blocks on.
            case SHADOW_AT + 100 -> {
                command(minecraft, "tp @s 0.5 72 383.5 0 0");
                minecraft.options.keyUp.setDown(true);
            }
            case SHADOW_AT + 166 -> minecraft.options.keyUp.setDown(false);
            case PALACE_AT -> command(minecraft, "bleach palace @s enter");
            // The dais on the terrace, over the great stair.
            case PALACE_AT + 62 -> command(minecraft, "tp @s 0.5 120 -50.5 180 0");
            case PALACE_AT + 70 -> minecraft.options.keyShift.setDown(true);
            case PALACE_AT + 109 -> minecraft.options.keyShift.setDown(false);
            case PALACE_AT + 202 -> {
                Vec3 post = RoyalKeeper.post(RoyalGuard.Person.ICHIBE);
                command(minecraft, "tp @s " + post.x + " " + post.y + " " + (post.z + 4.0) + " 180 0");
            }
            case PALACE_AT + 244 -> command(minecraft, "tp @s 0.5 213 -6.5 0 -40");
            case PALACE_AT + 294 -> command(minecraft, "bleach palace @s leave");
            case WAHRWELT_AT -> command(minecraft, "bleach wahrwelt @s enter");
            case WAHRWELT_AT + 62 -> command(minecraft, "bleach wahrwelt @s leave");
            case RUN_ENDS_AT -> {
                holdHuecoMundo(minecraft, false);
                holdCentre(minecraft, false);
                if (framesTimed == 0) {
                    fail(minecraft, "no frame drawn in the world was timed: the frame listener never ran");
                    return;
                }
                finished = true;
                logTimes();
                BleachMod.LOGGER.info(PASSED);
                minecraft.stop();
            }
            default -> {
                int since = ticksInWorld - MASKS_AT - 6;
                if (since >= 0 && ticksInWorld < HALF_MASK_AT && since % 6 == 0) {
                    command(minecraft, "bleach visored @s shape " + VisoredMask.values()[since / 6].getSerializedName());
                }
            }
        }
    }

    /** The checks of the Quincy in the world, each window from the step it follows. */
    private static void checkQuincyWorld(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        expectWithin(minecraft, 2535, 2560,
                () -> nearest(minecraft, QuincyElder.class, 8.0,
                        elder -> elder.isAlive() && !ClientSouls.isHiddenFromViewer(elder)) != null
                        && nearest(minecraft, QuincyHunter.class, 8.0,
                        hunter -> hunter.isAlive() && !ClientSouls.isHiddenFromViewer(hunter)) != null,
                "the Quincy NPCs never reached the client");
        expectWithin(minecraft, 2563, 2585, () -> minecraft.screen instanceof NpcDialogueScreen,
                "talking to the Elder did not open the dialogue");
        expectWithin(minecraft, 2587, 2610,
                () -> player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                        && QuincyRansotengai.trialOpen(soul, minecraft.level.getGameTime()),
                "the Elder's trial did not begin");
        if (expectWithin(minecraft, 2613, 2635,
                () -> QuincyRansotengai.isWoven(soul) && !player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "Ransōtengai never wove")) {
            shot(minecraft, "ransotengai");
        }
        expectWithin(minecraft, 2712, 2770,
                () -> soul.quincy().teaching().ransotengaiKnown() && !QuincyRansotengai.isWoven(soul),
                "the trial never taught Ransōtengai");
        if (expectWithin(minecraft, 2781, 2800, () -> minecraft.screen instanceof NpcDialogueScreen,
                "talking to the Hunter did not open the dialogue")) {
            shot(minecraft, "hunter_dialogue");
            minecraft.setScreen(null);
        }
        if (expectWithin(minecraft, 2806, 2820,
                () -> player.getItemBySlot(EquipmentSlot.CHEST).is(BleachTags.QUINCY_GARB)
                        && player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.WANDENREICH_CAP.get()),
                "the player is not wearing the Wandenreich uniform")) {
            shot(minecraft, "wandenreich");
        }
        if (expectWithin(minecraft, 2827, 2850, () -> minecraft.screen instanceof TailoringScreen,
                "the Tailoring Table did not open again")
                && minecraft.screen instanceof TailoringScreen tailoring) {
            tailoring.nextPage();
        }
        expectWithin(minecraft, 2861, 2890, () -> soul.hunt().bait().crushed() >= 1, "the bait site never opened");
        expectWithin(minecraft, 2893, 2960, () -> openRift(minecraft) != null, "the bait's Garganta never opened");
        // The boss bar of the site shows in this one.
        if (expectWithin(minecraft, 2961, 3020, () -> count(minecraft, Hollow.class, 48.0) >= 1,
                "the bait's wave brought no Hollow")) {
            shot(minecraft, "bait_wave");
        }
        if (expectWithin(minecraft, 3026, 3080, () -> crackedSky(minecraft) != null, "the finale never cracked the sky")) {
            GargantaRift sky = crackedSky(minecraft);
            if (sky != null) {
                look(minecraft, sky.getBoundingBoxForCulling().getCenter());
            }
            shot(minecraft, "sky_cracked");
        }
        // A Gillian pushes through the crack and sinks to the ground.
        expectWithin(minecraft, 3030, 3084,
                () -> nearest(minecraft, Gillian.class, 64.0,
                        gillian -> gillian.isAlive() && !ClientSouls.isHiddenFromViewer(gillian)) != null,
                "the finale brought no Gillian down through the sky");
        expectWithin(minecraft, 3086, 3140,
                () -> nearest(minecraft, GargantaRift.class, 64.0, rift -> rift.size() >= 3.0F) == null,
                "the sky crack never closed");
        expectWithin(minecraft, 3146, 3170, () -> QuincyRansotengai.isWoven(soul), "the command did not weave Ransōtengai");
        if (expectWithin(minecraft, 3176, 3200,
                () -> !QuincyRansotengai.isWoven(soul) && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "letting Ransōtengai go did not bring the collapse")) {
            shot(minecraft, "ransotengai_collapse");
        }
    }

    /** The checks of the Hollow player, each window from the step it follows. */
    private static void checkHollowPlayer(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (expectWithin(minecraft, 3250, 3300,
                () -> soul.state() == SoulState.HOLLOW && soul.hollow().hungerStarted() && armourShed(player)
                        && player.hasEffect(MobEffects.NIGHT_VISION) && player.getFoodData().getFoodLevel() == 20
                        // Peaceful filled the saturation earlier in the run: only the pin empties it.
                        && player.getFoodData().getSaturationLevel() == 0.0F,
                "the Hollow body never came on: soul hunger, the uniform shed, Hollow sight and a held food bar")) {
            shot(minecraft, "hollow_player");
        }
        if (expectWithin(minecraft, 3327, 3345,
                () -> (ClientSouls.appearance(player).hollowLook() & HollowPlayerLogic.LOOK_DEVOURING) != 0,
                "holding Devour on the Plus never opened the mask's jaw")) {
            shot(minecraft, "devour");
        }
        expectWithin(minecraft, 3392, 3409, () -> BODY_PARTS.stream().allMatch(part -> hasLook(player, part.lookBit())),
                "the parts grown by command never reached the client's own look");
        // The Plus's health reaches the client at once; its body goes 20 ticks later, which this does not wait for.
        expectWithin(minecraft, 3346, 3380,
                () -> subject instanceof PlusSpirit plus && (!plus.isAlive() || plus.isRemoved())
                        && soul.hollow().pluses() >= 1,
                "holding Devour did not devour the Plus");
        expectWithin(minecraft, 3389, 3410,
                () -> !soul.hollow().sight() && !player.hasEffect(MobEffects.NIGHT_VISION),
                "Sneak and Devour did not turn the Hollow sight off");
    }

    /** The checks of the Menos Grande, each window from the step it follows. */
    private static void checkMenos(Minecraft minecraft) {
        if (expectWithin(minecraft, 3438, 3480, () -> {
            Gillian gillian = nearest(minecraft, Gillian.class, 32.0,
                    g -> g.isAlive() && !ClientSouls.isHiddenFromViewer(g));
            Adjuchas adjuchas = nearest(minecraft, Adjuchas.class, 32.0,
                    a -> a.isAlive() && !ClientSouls.isHiddenFromViewer(a));
            return gillian != null && adjuchas != null && gillian.getParts().length == 2
                    && minecraft.level.getPartEntities().containsAll(Arrays.asList(gillian.getParts()))
                    && gillian.head().getBoundingBox().inflate(0.01).contains(HollowMask.maskCenter(gillian));
        }, "the summoned Menos never showed, or the Gillian's parts were not on its body")) {
            Gillian gillian = nearest(minecraft, Gillian.class, 32.0, Gillian::isAlive);
            if (gillian != null) {
                // The whole Gillian, and the Adjuchas below.
                look(minecraft, gillian.position().add(0.0, 6.0, 0.0));
            }
        }
        if (expectWithin(minecraft, 3496, 3530,
                () -> nearest(minecraft, CeroBeam.class, 16.0,
                        beam -> beam.isFired() && beam.reach().length() > 29.0) != null,
                "the summoned Cero never drew")) {
            shot(minecraft, "cero");
        }
    }

    /** The checks of the player's own Menos forms, each window from the step it follows. */
    private static void checkMenosPlayer(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (expectWithin(minecraft, 3550, 3680,
                () -> soul.tier(PowerPath.HOLLOW) == 2 && player.getScale() > 5.99F
                        && hasLook(player, HollowPlayerLogic.LOOK_GILLIAN),
                "the player never grew into a Gillian")) {
            shot(minecraft, "gillian_player");
        }
        if (expectWithin(minecraft, 3692, 3712,
                () -> ownCero(minecraft, player, CeroBeam::isCharging) != null && HollowKeys.ceroProgress(0.0F) > 0.0F,
                "holding the Cero key never gathered a Cero")) {
            shot(minecraft, "cero_player_charge");
        }
        if (expectWithin(minecraft, 3726, 3740, () -> ownCero(minecraft, player, CeroBeam::isFired) != null,
                "letting the Cero key go never fired the Cero")) {
            shot(minecraft, "cero_player");
        }
        if (expectWithin(minecraft, 3747, 3770,
                () -> soul.tier(PowerPath.HOLLOW) == 3 && Math.abs(player.getScale() - 1.5F) < 0.01F
                        && hasLook(player, HollowPlayerLogic.LOOK_ADJUCHAS),
                "the player never became an Adjuchas")) {
            shot(minecraft, "adjuchas_player");
        }
        if (expectWithin(minecraft, 3777, 3795,
                () -> soul.tier(PowerPath.HOLLOW) == 4 && Math.abs(player.getScale() - 1.0F) < 0.01F
                        && hasLook(player, HollowPlayerLogic.LOOK_VASTO_LORDE),
                "the player never became a Vasto Lorde")) {
            shot(minecraft, "vasto_lorde_player");
        }
    }

    /** The checks of the Arrancar, its Resurrección and its arts, each window from the step it follows. */
    private static void checkArrancar(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (expectWithin(minecraft, 3802, 3830,
                () -> soul.state() == SoulState.ARRANCAR && soul.tier(PowerPath.HOLLOW) == 4
                        && ArrancarLogic.isOwnBlade(player.getMainHandItem(), player)
                        && !hasLook(player, HollowPlayerLogic.LOOK_RESURRECCION)
                        && Math.abs(player.getScale() - 1.0F) < 0.01F
                        && soul.hollow().arrancar().rank().seat() == 6
                        && ArrancarRank.lookNumber(ClientSouls.appearance(player).hollowLook()) == 6,
                "the Vasto Lorde never became an Arrancar with its own blade in hand, seated as the Sexta Espada")) {
            shot(minecraft, "arrancar");
        }
        if (expectWithin(minecraft, 3842, 3870,
                () -> hasLook(player, HollowPlayerLogic.LOOK_RESURRECCION)
                        && hasLook(player, HollowPlayerLogic.LOOK_VASTO_LORDE)
                        && player.getMaxHealth() > 79.9F,
                "the Release key never called out the Resurrección")) {
            shot(minecraft, "resurreccion");
        }
        expectWithin(minecraft, 3877, 3895,
                () -> !hasLook(player, HollowPlayerLogic.LOOK_RESURRECCION)
                        && soul.hollow().arrancar().releaseReadyAt() > player.level().getGameTime(),
                "the Seal key never sealed the Resurrección, or its wait never reached the client");
        expectWithin(minecraft, 3904, 3915,
                () -> horizontalDistance(player.position(), dashFrom) >= SONIDO_MIN_DISTANCE,
                "the Arrancar's Sonído never went further than a first Shunpo");
        if (expectWithin(minecraft, 3947, 3970,
                () -> nearest(minecraft, PlusSpirit.class, 12.0, plus -> SenseKeys.marked(plus) == SoulKind.SOUL) != null,
                "Pesquisa never marked the Plus behind the wall as a soul")) {
            shot(minecraft, "pesquisa");
        }
        if (expectWithin(minecraft, 3996, 4015,
                () -> ownCero(minecraft, player, beam -> beam.radius() > 1.9F
                        && beam.colour() == ArrancarLogic.blade(player.getUUID()).colour()) != null,
                "the sneaking Cero key never gathered a Gran Rey Cero in the blade's colour")) {
            shot(minecraft, "gran_rey_cero");
        }
        expectWithin(minecraft, 4012, 4035,
                () -> soul.hollow().arrancar().granReyCeroReadyAt() > player.level().getGameTime()
                        && soul.reiryoku() < 1300.0F,
                "the Gran Rey Cero never fired and was paid for");
        expectWithin(minecraft, 4043, 4050, () -> player.getVehicle() instanceof NegacionLight,
                "the player never stood in the Negación light");
        if (expectWithin(minecraft, 4060, 4092,
                () -> negacionFrom != null && player.getY() - negacionFrom.y >= NEGACION_MIN_RISE,
                "the Negación light never lifted the player")) {
            shot(minecraft, "negacion");
        }
        expectWithin(minecraft, 4097, 4115,
                () -> !player.isPassenger() && player.hasEffect(MobEffects.SLOW_FALLING),
                "sneaking never left the Negación light, or left it without Slow Falling");
        if (expectWithin(minecraft, 4122, 4140, () -> ArrancarUniformItem.isFullSet(player),
                "the Arrancar uniform was never worn")) {
            shot(minecraft, "arrancar_uniform");
        }
        if (expectWithin(minecraft, 4152, 4175,
                () -> seenNpc(minecraft, npc -> npc.tattooNumber() == 3
                        && ArrancarLogic.isArrancarBlade(npc.getMainHandItem())
                        && npc.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ARRANCAR_HAKAMA.get())
                        && npc.getItemBySlot(EquipmentSlot.CHEST).isEmpty())
                        && seenNpc(minecraft, npc -> npc.tattooNumber() == 0
                        && npc.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARRANCAR_JACKET.get())),
                "the Arrancar NPCs never stood dressed and armed with the Privaron's 3")) {
            shot(minecraft, "arrancar_npc");
        }
        if (expectWithin(minecraft, 4188, 4200,
                () -> nearest(minecraft, CajaNegacion.class, 8.0,
                        caja -> caja.phase() == CajaNegacion.Phase.CLOSING && !caja.getPassengers().isEmpty()) != null,
                "the Caja Negación never closed on the Número")) {
            shot(minecraft, "caja_negacion");
        }
        expectWithin(minecraft, 4204, 4220,
                () -> nearest(minecraft, ArrancarNpc.class, 8.0,
                        npc -> npc.getVehicle() instanceof CajaNegacion caja && caja.phase() == CajaNegacion.Phase.HOLDING
                                && ClientSouls.isHiddenFromViewer(npc)) != null,
                "the Número was never hidden in the Caja Negación");
        expectWithin(minecraft, 4224, 4235, () -> seenNpc(minecraft, npc -> npc.tattooNumber() == 0 && !npc.isPassenger()),
                "the Número never came back out of the Caja Negación");
        if (expectWithin(minecraft, 4240, 4265,
                () -> player.getVehicle() instanceof CajaNegacion caja && caja.phase() == CajaNegacion.Phase.HOLDING,
                "the player was never held in the Caja Negación")) {
            shot(minecraft, "caja_inside");
        }
        expectWithin(minecraft, 4283, 4295, () -> !player.isPassenger() && player.hasEffect(MobEffects.SLOW_FALLING),
                "the Caja Negación never let the player go, or let it go without Slow Falling");
    }

    /** The checks of the inner Hollow, each window from the step it follows. */
    private static void checkVisored(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (expectWithin(minecraft, 4306, 4330,
                () -> nearest(minecraft, InnerHollow.class, 12.0, hollow -> hollow.isAlive()
                        && !ClientSouls.isHiddenFromViewer(hollow) && !hollow.getMainHandItem().isEmpty()) != null
                        && soul.shinigami().visored().rooted(),
                "the inner Hollow never came out beside the player with its copied blade, or its root never reached"
                        + " the client")) {
            shot(minecraft, "inner_hollow");
        }
        expectWithin(minecraft, 4316, 4340,
                () -> soul.shinigami().visored().subdued()
                        && nearest(minecraft, InnerHollow.class, 12.0, hollow -> true) == null,
                "the beaten inner Hollow never went, or the win never reached the client");
    }

    /** The checks of the Visored's Hollow mask, each window from the step it follows. */
    private static void checkVisoredMask(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (expectWithin(minecraft, 4346, 4365,
                () -> soul.shinigami().visored().masked() && hasLook(player, HollowPlayerLogic.LOOK_MASK),
                "the Hollow mask put on by command never reached the client, or its look never did")) {
            shot(minecraft, "visored_mask");
        }
        if (expectWithin(minecraft, 4372, 4385, () -> soul.shinigami().visored().masked(),
                "the Hollow mask came off before the Hollow Mask key was pressed")) {
            shot(minecraft, "visored_mask_edge");
        }
        expectWithin(minecraft, 4393, 4415,
                () -> !soul.shinigami().visored().masked() && !hasLook(player, HollowPlayerLogic.LOOK_MASK)
                        && soul.shinigami().visored().maskReadyAt() > player.level().getGameTime(),
                "the Hollow Mask key never took the mask off, or its wait never reached the client");
    }

    /** The checks of the masked Visored's arts, each window from the step it follows. */
    private static void checkVisoredArts(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        expectWithin(minecraft, 4452, 4464, () -> ZanpakutoItem.blade(player.getMainHandItem()).released(),
                "Zangetsu was not released again for the Visored");
        expectWithin(minecraft, 4466, 4474,
                () -> soul.shinigami().visored().masked()
                        && soul.shinigami().visored().maskTrainedTicks() >= VISORED_TRAINED_TICKS,
                "the Hollow mask put on again by command, or the masks' training, never reached the client");
        if (expectWithin(minecraft, 4477, 4500,
                () -> ownCero(minecraft, player,
                        beam -> beam.isCharging() && beam.colour() == HollowCero.VISORED_CRIMSON) != null
                        && HollowKeys.ceroProgress(0.0F) > 0.0F,
                "holding the Cero key with the mask on never gathered a crimson Cero")) {
            shot(minecraft, "visored_cero_charge");
        }
        if (expectWithin(minecraft, 4511, 4530,
                () -> ownCero(minecraft, player, beam -> beam.isFired() && beam.colour() == HollowCero.VISORED_CRIMSON
                        && beam.radius() > 1.9F) != null,
                "letting the Cero key go never fired the masked Visored's wide crimson Cero")) {
            shot(minecraft, "visored_cero");
        }
        // Once it has faded in, so the shot shows it whole.
        if (expectWithin(minecraft, 4561, 4580,
                () -> nearest(minecraft, GetsugaTensho.class, 48.0, crescent -> crescent.isBlack() && crescent.age() >= 2)
                        != null,
                "the masked Visored's Getsuga Tenshō never reached the client as the black one")) {
            shot(minecraft, "visored_getsuga");
        }
    }

    /** The checks of the Hollow's hold, each window from the step it follows. */
    private static void checkVisoredTakeover(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (expectWithin(minecraft, 4612, 4640,
                () -> hasLook(player, HollowPlayerLogic.LOOK_TAKEN_OVER) && !hasLook(player, HollowPlayerLogic.LOOK_MASK)
                        && soul.shinigami().visored().rooted() && !soul.shinigami().visored().subdued(),
                "the Hollow's hold by command never reached the client as the half mask of a Hollow not yet beaten")) {
            shot(minecraft, "visored_half_mask");
        }
        // With no mask on, the edge drawn is the left half the half mask gives.
        if (expectWithin(minecraft, 4650, 4665,
                () -> hasLook(player, HollowPlayerLogic.LOOK_TAKEN_OVER) && !soul.shinigami().visored().masked(),
                "the Hollow let go of the body before the Hollow Mask key was pressed")) {
            shot(minecraft, "visored_half_mask_edge");
        }
        // The weariness comes only with a tear-off or a run-out, and the run-out is still seconds away.
        expectWithin(minecraft, 4673, 4690,
                () -> !hasLook(player, HollowPlayerLogic.LOOK_TAKEN_OVER) && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "the Hollow Mask key never tore the half mask off, or the weariness after it never reached the client");
    }

    /**
     * The checks of Kidō, each window from the step it follows. Two checks after one step start a tick apart, since a
     * window is known by its first tick.
     */
    private static void checkKido(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        expectWithin(minecraft, 4713, 4730, () -> soul.level(Stat.KIDO) == 10 && soul.xp(Stat.KIDO) >= 1,
                "the Kidō key never cast Shō (the action bar last read: " + lastActionBar() + ")");
        // Shō does about 3 of its 20; a villager is no spirit, so anyone sees it hurt.
        expectWithin(minecraft, 4714, 4730,
                () -> nearest(minecraft, Villager.class, 8.0, villager -> villager.getHealth() < villager.getMaxHealth())
                        != null,
                "Shō never struck the villager");
        if (expectWithin(minecraft, 4741, 4757,
                () -> chosenIs(soul, KidoSpell.BYAKURAI) && chosenShown(minecraft, KidoSpell.BYAKURAI),
                "Sneak and the Kidō key never chose Byakurai, or the action bar never named it")) {
            shot(minecraft, "kido_chosen");
        }
        // The colour is the client's own copy of the spell's, so this also proves the spells reached it. Once the trace
        // has been drawn, so the shot shows it.
        if (expectWithin(minecraft, 4761, 4780, () -> ownTrace(minecraft, player, KidoSpell.BYAKURAI) != null,
                "the Kidō key never cast Byakurai, or its trace never reached the client in the synced spell's colour"
                        + " (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_byakurai");
        }
        // Shō gave 2 with its strike, and Byakurai gives at least 2 more. Its 32 reiryoku come back too fast to check.
        expectWithin(minecraft, 4762, 4780, () -> soul.xp(Stat.KIDO) >= 4, "Byakurai never trained Kidō");
        // Choosing a spell with an incantation prints it in the player's own chat, as the client's copy of it reads.
        expectWithin(minecraft, 4776, 4789,
                () -> chosenIs(soul, KidoSpell.SHAKKAHO) && chatShows(incantation(minecraft, KidoSpell.SHAKKAHO, 0)),
                "Sneak and the Kidō key never chose Shakkahō, or its incantation never reached the chat");
        // The chant sent at 4790 takes 30 ticks to say, so a trace this soon would be a cast that never waited for it.
        if (ticksInWorld >= 4791 && ticksInWorld <= 4815) {
            int crimson = colourOf(minecraft, KidoSpell.SHAKKAHO);
            expect(minecraft, ownCero(minecraft, player, beam -> beam.colour() == crimson) == null,
                    "Shakkahō went off before its chant was done");
        }
        // The line is kept from the chat, and the server speaks it instead, to its caster too, as a system line.
        expectWithin(minecraft, 4791, 4815, () -> spokenBack(player, incantation(minecraft, KidoSpell.SHAKKAHO, 0)),
                "the chant was never spoken back to its caster");
        if (expectWithin(minecraft, 4821, 4860, () -> ownTrace(minecraft, player, KidoSpell.SHAKKAHO) != null,
                "the chant of Shakkahō never cast it, or its crimson trace never reached the client"
                        + " (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_shakkaho");
        }
        // Shō and Byakurai left at least 4, a chant of Shakkahō gives 6, or 8 with its strike, and a cast by name at most
        // 4. Kidō 11 is 420 xp from 10, so nothing rolls over into a level and the count only grows.
        expectWithin(minecraft, 4822, 4860, () -> soul.xp(Stat.KIDO) >= 10,
                "the chant of Shakkahō never trained Kidō twice over");
        if (expectWithin(minecraft, 4921, 4955, () -> ownTrace(minecraft, player, KidoSpell.SOKATSUI) != null,
                "the English chant of Sōkatsui never cast it, or its blue trace never reached the client"
                        + " (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_sokatsui");
        }
        // Kidō 18 teaches Tenran, the spell after Sōkatsui.
        expectWithin(minecraft, 4977, 4989, () -> chosenIs(soul, KidoSpell.TENRAN),
                "Sneak and the Kidō key never chose Tenran");
        // The gust's pale streak along its middle is the one part of it a client can be asked about.
        if (expectWithin(minecraft, 4991, 5010, () -> ownTrace(minecraft, player, KidoSpell.TENRAN) != null,
                "the Kidō key never cast Tenran, or its pale trace never reached the client"
                        + " (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_tenran");
        }
        // About 3.6 of its 20 bare-handed, 5.1 with a zanpakutō at hand. A villager with no free will is never seen pushed.
        expectWithin(minecraft, 4992, 5010,
                () -> nearest(minecraft, Villager.class, 8.0,
                        villager -> villager.isAlive() && villager.getHealth() < villager.getMaxHealth()) != null,
                "Tenran never struck the villager");
        expectWithin(minecraft, 5030, 5049, () -> chosenIs(soul, KidoSpell.RAIKOHO),
                "Sneak and the Kidō key never chose Raikōhō");
        // The key held from 5060 gathers it for a second first, so a yellow bolt this soon never waited for the gather.
        if (ticksInWorld >= 5061 && ticksInWorld <= 5075) {
            int yellow = colourOf(minecraft, KidoSpell.RAIKOHO);
            expect(minecraft, ownCero(minecraft, player, beam -> beam.isFired() && beam.colour() == yellow) == null,
                    "Raikōhō went off before it had gathered");
        }
        // The orb is a charging Cero in the spell's colour at the palm, which the camera behind the player sees.
        if (expectWithin(minecraft, 5062, 5075,
                () -> ownCero(minecraft, player,
                        beam -> beam.isCharging() && beam.colour() == colourOf(minecraft, KidoSpell.RAIKOHO)) != null,
                "holding the Kidō key never gathered Raikōhō's orb, or it never reached the client")) {
            shot(minecraft, "kido_raikoho_gather");
        }
        // Shut before the let-go at 5106, and only a bolt longer than the orb's own harmless 1-block shot, which the orb
        // fires if nothing looses the gather: so only the gather going off by itself can pass it.
        if (expectWithin(minecraft, 5076, 5105, () -> ownCero(minecraft, player, beam -> beam.isFired()
                        && beam.colour() == colourOf(minecraft, KidoSpell.RAIKOHO) && beam.firedAge(0.0F) >= 1.0F
                        && beam.reach().length() > 2.0) != null,
                "Raikōhō never went off once gathered, or its yellow trace never reached the client"
                        + " (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_raikoho");
        }
        expectWithin(minecraft, 5138, 5150, () -> chosenIs(soul, KidoSpell.SAI), "Sneak and the Kidō key never chose Sai");
        // A mob's effects never reach a client, so the trace is what a client can be asked about a bind: one that met the
        // villager four blocks south runs about 3 blocks from the hand, and a miss runs on to the ray's end, about 7½
        // blocks for Sai and 11½ for Hainawa.
        if (expectWithin(minecraft, 5191, 5210, () -> bindSeen(minecraft, player, KidoSpell.SAI, 2.0, 5.0, 5191),
                "the Kidō key never cast Sai at the villager, or its trace never reached the client or did not stop at"
                        + " the villager (the action bar last read: " + lastActionBar() + "; "
                        + lastTrace(minecraft, player) + ")")) {
            shot(minecraft, "kido_sai");
        }
        expectWithin(minecraft, 5210, 5222, () -> chosenIs(soul, KidoSpell.HAINAWA),
                "Sneak and the Kidō key never chose Hainawa");
        if (expectWithin(minecraft, 5229, 5250, () -> bindSeen(minecraft, player, KidoSpell.HAINAWA, 2.0, 5.0, 5229),
                "the Kidō key never cast Hainawa at the villager, or its trace never reached the client or did not stop"
                        + " at the villager (the action bar last read: " + lastActionBar() + "; "
                        + lastTrace(minecraft, player) + ")")) {
            shot(minecraft, "kido_hainawa");
        }
        expectWithin(minecraft, 5278, 5289,
                () -> chosenIs(soul, KidoSpell.GEKI) && chatShows(incantation(minecraft, KidoSpell.GEKI, 0)),
                "Sneak and the Kidō key never chose Geki after Hainawa, or its incantation never reached the chat");
        // The chant sent at 5290 takes 30 ticks to say, so a trace this soon would be a cast that never waited for it.
        if (ticksInWorld >= 5291 && ticksInWorld <= 5315) {
            int red = colourOf(minecraft, KidoSpell.GEKI);
            expect(minecraft, ownCero(minecraft, player, beam -> beam.colour() == red) == null,
                    "Geki went off before its chant was done");
        }
        expectWithin(minecraft, 5291, 5315, () -> spokenBack(player, incantation(minecraft, KidoSpell.GEKI, 0)),
                "the chant of Geki was never spoken back to its caster");
        // A bind that holds as well as binds shows the client nothing more than one that binds: its trace stops at the
        // villager, about 3 blocks from the hand, where a miss runs on to about 9½ blocks for Geki and 15½ for Rikujōkōrō.
        if (expectWithin(minecraft, 5316, 5360, () -> bindSeen(minecraft, player, KidoSpell.GEKI, 2.0, 5.0, 5316),
                "the chant of Geki never cast it, or its red trace never reached the client or did not stop at the"
                        + " villager (the action bar last read: " + lastActionBar() + "; "
                        + lastTrace(minecraft, player) + ")")) {
            shot(minecraft, "kido_geki");
        }
        // Sekienton after Geki: so the order of the Bakudō holds on a real client too. With no incantation, nothing is
        // printed, so the action bar is what names it.
        expectWithin(minecraft, 5343, 5352,
                () -> chosenIs(soul, KidoSpell.SEKIENTON) && chosenShown(minecraft, KidoSpell.SEKIENTON),
                "Sneak and the Kidō key never chose Sekienton after Geki, or the action bar never named it");
        // The chant sent at 5355 goes off about 5396, so a trace this soon would be a cast that never waited for it.
        if (ticksInWorld >= 5356 && ticksInWorld <= 5390) {
            int pale = colourOf(minecraft, KidoSpell.RIKUJOKORO);
            expect(minecraft, ownCero(minecraft, player, beam -> beam.colour() == pale) == null,
                    "Rikujōkōrō went off before its chant was done");
        }
        expectWithin(minecraft, 5356, 5380, () -> spokenBack(player, incantation(minecraft, KidoSpell.RIKUJOKORO, 0)),
                "the chant of Rikujōkōrō was never spoken back to its caster");
        // From the tick after the check above, so no tick goes unwatched; a trace whose call came sooner is not taken.
        if (expectWithin(minecraft, 5391, 5440, () -> bindSeen(minecraft, player, KidoSpell.RIKUJOKORO, 2.0, 5.0, 5391),
                "the chant of Rikujōkōrō never cast it, or its pale yellow trace never reached the client or did not stop"
                        + " at the villager (the action bar's last lines: " + recentActionBar() + "; "
                        + lastTrace(minecraft, player) + ")")) {
            shot(minecraft, "kido_rikujokoro");
        }
        // The smoke itself is seen only by those who see spirits, and what it does to a mob never reaches a client; the
        // caster's own effects do, and the call.
        if (expectWithin(minecraft, 5533, 5560, () -> {
            MobEffectInstance speed = player.getEffect(MobEffects.MOVEMENT_SPEED);
            return speed != null && speed.getAmplifier() == 1 && !player.hasEffect(MobEffects.BLINDNESS)
                    && callShown(minecraft, KidoSpell.SEKIENTON);
        }, "the Kidō key never raised Sekienton, or its Speed II never reached the client, or it blinded its own caster"
                + " (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_sekienton");
        }
        expectWithin(minecraft, 5578, 5595,
                () -> chosenIs(soul, KidoSpell.ENKOSEN) && chosenShown(minecraft, KidoSpell.ENKOSEN),
                "Sneak and the Kidō key never chose Enkōsen after Sekienton, or the action bar never named it");
        // The ring before the eyes is drawn for those who see spirits only, so the call is what a client can be asked.
        if (expectWithin(minecraft, 5748, 5759, () -> callShown(minecraft, KidoSpell.ENKOSEN),
                "the Kidō key never raised Enkōsen (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_enkosen");
        }
        // A hurt refused fails the command, whose failure comes to the player as a system line in the chat.
        expectWithin(minecraft, 5762, 5775,
                () -> chatShows(Component.translatable("commands.damage.invulnerable").getString())
                        && player.getHealth() + player.getAbsorptionAmount() >= healthBefore,
                "Enkōsen never took a blow of 4 from two blocks ahead, or the blow landed");
        expectWithin(minecraft, 5777, 5795,
                () -> player.getHealth() + player.getAbsorptionAmount() < healthBefore - 0.5F,
                "a blow of 4 from two blocks behind never landed past Enkōsen");
        // Rikujōkōrō and then Dankū after Enkōsen: so the order of the Bakudō holds on a real client to the last.
        expectWithin(minecraft, 5818, 5827, () -> chosenIs(soul, KidoSpell.RIKUJOKORO),
                "Sneak and the Kidō key never chose Rikujōkōrō after Enkōsen");
        expectWithin(minecraft, 5838, 5855,
                () -> chosenIs(soul, KidoSpell.DANKU) && chosenShown(minecraft, KidoSpell.DANKU),
                "Sneak and the Kidō key never chose Dankū after Rikujōkōrō, or the action bar never named it");
        // The wall is drawn for those who see spirits only, from its synced facing and size, which shape its box too.
        if (expectWithin(minecraft, 5923, 5940, () -> callShown(minecraft, KidoSpell.DANKU)
                        && nearest(minecraft, DankuWall.class, 6.0, wall -> standsAhead(player, wall)) != null,
                "the Kidō key never raised Dankū, or its wall never reached the client 2 blocks south of the player"
                        + " (the action bar last read: " + lastActionBar() + ")")) {
            shot(minecraft, "kido_danku");
        }
        expectWithin(minecraft, 6045, 6070, () -> count(minecraft, DankuWall.class, 8.0) == 0,
                "Dankū's wall still stood long after its 6 seconds");
        // Kaidō after Dankū: so it comes last of all on a real client too, named alone.
        expectWithin(minecraft, 6098, 6125,
                () -> chosenIs(soul, KidoSpell.KAIDO) && chosenShown(minecraft, KidoSpell.KAIDO),
                "Sneak and the Kidō key never chose Kaidō after Dankū, or the action bar never named it");
        expectWithin(minecraft, 6112, 6140,
                () -> nearest(minecraft, Villager.class, 4.0,
                        villager -> villager.isAlive() && villager.getHealth() <= 10.5F) != null,
                "the villager two blocks south never took a blow of 10");
        // Health is sent to every client, so the villager's rise is what a client can be asked; the motes are the shot's.
        if (expectWithin(minecraft, 6243, 6270, () -> healShown(minecraft, false)
                        && nearest(minecraft, Villager.class, 4.0, villager -> villager.getHealth() >= 13.5F) != null,
                "the Kidō key held never began Kaidō on the villager, or never healed it (the villager's health: "
                        + villagerHealth(minecraft) + "; the action bar's last lines: " + recentActionBar()
                        + (ticksInWorld == 6270 ? "; on the server: " + serverHeal(minecraft) : "") + ")")) {
            shot(minecraft, "kido_kaido");
        }
        expectWithin(minecraft, 6285, 6315,
                () -> nearest(minecraft, Villager.class, 4.0, villager -> villager.getHealth() >= 19.5F) != null,
                "three seconds of Kaidō never healed the villager whole");
        expectWithin(minecraft, 6327, 6345, () -> player.getHealth() <= player.getMaxHealth() - 6.0F,
                "a blow of 8 with no attacker never landed on the player");
        expectWithin(minecraft, 6353, 6380, () -> healShown(minecraft, true) && player.getHealth() >= healthBefore + 1.5F,
                "with no one in reach, the Kidō key held never healed the player's own wounds (the action bar's last"
                        + " lines: " + recentActionBar()
                        + (ticksInWorld == 6380 ? "; on the server: " + serverHeal(minecraft) : "") + ")");
        expectWithin(minecraft, 6392, 6420, () -> player.getHealth() >= healthBefore + 5.5F,
                "three seconds of Kaidō never healed the player's own wounds by three hearts");
        // The Kidō page, once drawn: all 14 spells, Shō first and Kaidō last, and Kaidō, chosen, shows its heal.
        if (expectWithin(minecraft, 6463, 6480, () -> minecraft.screen instanceof KidoScreen page
                        && page.listed().size() == 14 && page.listed().get(0).is(KidoSpell.SHO)
                        && page.listed().get(13).is(KidoSpell.KAIDO) && chosenIs(soul, KidoSpell.KAIDO),
                "the soul screen's Kidō button never opened a page of 14 spells with Kaidō chosen")) {
            shot(minecraft, "kido_page");
        }
        // The click reached the server, which chose Sōkatsui and said so as Sneak + U would, and the choice came back.
        expectWithin(minecraft, 6493, 6520, () -> minecraft.screen instanceof KidoScreen
                        && chosenIs(soul, KidoSpell.SOKATSUI) && chosenShown(minecraft, KidoSpell.SOKATSUI)
                        && chatShows(incantation(minecraft, KidoSpell.SOKATSUI, 0))
                        && serverChosen(minecraft, KidoSpell.SOKATSUI),
                "a click on Sōkatsui's row never chose it (the action bar's last lines: " + recentActionBar() + ")");
        // Back on the page went back to the soul screen, which built its buttons again, the Kidō button among them.
        expectWithin(minecraft, 6531, 6548, () -> minecraft.screen instanceof SoulStatsScreen stats
                && stats.kidoButton() != null, "the Kidō page's Back button never went back to the soul screen");
    }

    /**
     * The checks of Soul Society, each window from the step it follows: the blade turned and the gate open, the court,
     * the lawn and the wall seen, the Academy in Seireitei and the lawn again, and home again by a gate from there.
     */
    private static void checkSoulSociety(Minecraft minecraft, LocalPlayer player) {
        Component turning = Component.translatable("message.bleach.senkaimon.turning");
        expectWithin(minecraft, 6603, 6628, () -> actionBarShows(turning),
                "holding the Gate key never turned the blade (the action bar's last lines: " + recentActionBar() + ")");
        // From a little before the turn is done to the tick before the tp into the gate.
        expectWithin(minecraft, 6630, 6654, () -> gateAhead(minecraft, player),
                "the turned blade never opened a Senkaimon two blocks south of the player, facing it, 3 wide and 4 tall"
                        + " (the action bar's last lines: " + recentActionBar() + ")");
        expectWithin(minecraft, 6665, COURT_BY_TICK, () -> atCourt(minecraft, player),
                "the Senkaimon never brought the player to its court in Seireitei at y 72 (it is in "
                        + minecraft.level.dimension().location() + " at " + player.blockPosition().toShortString()
                        + ", its chunk " + (minecraft.level.hasChunkAt(player.blockPosition()) ? "loaded" : "not loaded")
                        + ", the court's block " + minecraft.level.getBlockState(BlockPos.containing(TravelLogic.COURT)
                                .below()) + "; the action bar's last lines: " + recentActionBar() + ")");
        expectWithin(minecraft, 6812, 6890, () -> onLawn(minecraft, player),
                "the tp never stood the player on Seireitei's lawn at y 72 (it is in "
                        + minecraft.level.dimension().location() + " at " + player.blockPosition().toShortString()
                        + ", its chunk " + (minecraft.level.hasChunkAt(player.blockPosition()) ? "loaded" : "not loaded")
                        + ", the lawn's block " + minecraft.level.getBlockState(BlockPos.containing(SOUL_SOCIETY_X,
                                SeireiteiPlan.PLATEAU_Y - 1, SOUL_SOCIETY_Z)) + ")");
        expectWithin(minecraft, 6850, WALL_BY_TICK, () -> wallStands(minecraft.level),
                "the Seireiheki never reached the client as the plan lays it: Sekkiseki to y 111 by a gate house, its"
                        + " great gate down by its wicket (the client holds " + wallSeen(minecraft.level) + ")");
        expectWithin(minecraft, 7010, 7090, () -> minecraft.level.dimension() == BleachWorlds.SOUL_SOCIETY
                        && player.onGround() && Math.abs(player.getY() - SeireiteiPlan.ACADEMY_FLOOR_Y) < 0.01
                        && academyStands(minecraft.level) && !instructorsNear(minecraft, 32.0).isEmpty(),
                "the Academy never stood in Seireitei with its instructor (the player is in "
                        + minecraft.level.dimension().location() + " at " + player.blockPosition().toShortString() + ")");
        expectWithin(minecraft, 7105, 7180, () -> onLawn(minecraft, player),
                "the tp never stood the player on the lawn again before the gate home");
        HellButterfly butterfly = ticksInWorld >= 7197 && ticksInWorld <= 7206
                ? nearest(minecraft, HellButterfly.class, SUMMONED_RANGE, Entity::isAlive) : null;
        if (butterfly != null) {
            look(minecraft, butterfly.getBoundingBox().getCenter());
        }
        expectWithin(minecraft, 7197, 7205, () -> butterfly != null, "the Hell Butterfly let out by the player never showed");
        expectWithin(minecraft, 7215, 7299, () -> count(minecraft, HellButterfly.class, 64.0) >= 2,
                "no Hell Butterfly came by itself about a soul in Seireitei");
        // The cooldown line shows here instead if the first gate's wait had not run.
        expectWithin(minecraft, 7323, 7348, () -> actionBarShows(turning),
                "in Soul Society, holding the Gate key never turned the blade (the action bar's last lines: "
                        + recentActionBar() + ")");
        expectWithin(minecraft, 7350, 7369, () -> gateAhead(minecraft, player),
                "in Soul Society, the turned blade never opened a Senkaimon two blocks south of the player (the action"
                        + " bar's last lines: " + recentActionBar() + ")");
        // Home to the bottom centre of the block it left from, at most 0.71 across from where it stood.
        expectWithin(minecraft, 7380, 7480, () -> minecraft.level.dimension() == Level.OVERWORLD && player.onGround()
                        && horizontalDistance(player.position(), returnTo) < 1.0
                        && Math.abs(player.getY() - returnTo.y) < 0.01,
                "the Senkaimon from Soul Society never brought the player home (it is in "
                        + minecraft.level.dimension().location() + " at " + player.position() + ", not by " + returnTo
                        + "; the action bar's last lines: " + recentActionBar() + ")");
    }

    /** The checks of the crossing of the Dangai by a third gate, each window from the step it follows. */
    private static void checkDangai(Minecraft minecraft, LocalPlayer player) {
        // A fresh line: the turn's from Soul Society was forgotten at 7500.
        Component turning = Component.translatable("message.bleach.senkaimon.turning");
        expectWithin(minecraft, 7508, 7533, () -> actionBarShows(turning),
                "with no Jigokuchō, holding the Gate key never turned the blade (the action bar's last lines: "
                        + recentActionBar() + ")");
        expectWithin(minecraft, 7535, 7559, () -> gateAhead(minecraft, player),
                "the third gate never opened two blocks south (the action bar's last lines: " + recentActionBar() + ")");
        // From two ticks after the pass, which the loading screen does not count, to the tick before the screenshot. On
        // its last tick, a failure also reads the pass on the server, which only then is worth the wait.
        boolean failing = ticksInWorld == 7614 && !windowsPassed.contains(7586);
        if (expectWithin(minecraft, 7586, 7614, () -> atLaneStart(minecraft, player),
                "the gate without a Jigokuchō never set the player at a Dangai lane's start (it is in "
                        + minecraft.level.dimension().location() + " at " + player.position() + ", beside it "
                        + laneWalls(minecraft, player) + "; the action bar's last lines: " + recentActionBar()
                        + (failing ? "; on the server: " + serverPass(minecraft) : "") + ")")) {
            // How near the window's end the pass comes, by the clock and by the server's ticks, read without waiting.
            MinecraftServer server = minecraft.getSingleplayerServer();
            BleachMod.LOGGER.info("Smoke test: at a Dangai lane's start at {}, {} ms and {} server ticks after the tp into "
                    + "the third gate", ticksInWorld, (System.nanoTime() - thirdGateTpAt) / 1_000_000L,
                    server == null ? "no" : server.getTickCount() - thirdGateTpTick);
        }
        Component entered = Component.translatable("message.bleach.dangai.entered");
        expectWithin(minecraft, 7587, 7639, () -> actionBarShows(entered),
                "the Dangai's entry line never showed (the action bar's last lines: " + recentActionBar() + ")");
        // Sent as the player entered, the lane's Kōtotsu waits with its front at the lane's start until the look back.
        expectWithin(minecraft, 7588, 7621, () -> count(minecraft, Kototsu.class, 4.0) == 1,
                "no Kōtotsu waited at the lane's start (" + count(minecraft, Kototsu.class, 4.0) + " within 4 blocks of the"
                        + " player at " + player.position() + ")");
        // From the tp to before the walk can reach the lane's end, 9 ticks from 7646 at the slowest.
        expectWithin(minecraft, 7642, 7652, () -> minecraft.level.dimension() == BleachWorlds.DANGAI
                        && player.getZ() > LANE_END_Z - 0.5,
                "the tp never put the player near its lane's end (it is in " + minecraft.level.dimension().location()
                        + " at " + player.position() + ")");
        // From the walk, a tick for the server to see it and the loading screen, to a long stall while the server makes
        // the district's column: the client counts on through that, the player standing in the lane. The slow fall from
        // 24 blocks takes about 92 ticks, so the screenshot 20 ticks after the window passes is taken in the air.
        double fromCentre = horizontalDistance(player.position(), Vec3.ZERO);
        if (expectWithin(minecraft, 7658, 7860, () -> minecraft.level.dimension() == BleachWorlds.SOUL_SOCIETY
                        && player.hasEffect(MobEffects.SLOW_FALLING) && !player.onGround()
                        && fromCentre >= SeireiteiPlan.districtStart(1)
                        && fromCentre <= SeireiteiPlan.districtStart(DangaiLogic.EXIT_DISTRICTS + 1),
                "the lane's end never let the player out over the Rukongai, falling slowly (it is in "
                        + minecraft.level.dimension().location() + " at " + player.position() + ", " + Math.round(fromCentre)
                        + " blocks from the centre, falling slowly " + player.hasEffect(MobEffects.SLOW_FALLING)
                        + ", on the ground " + player.onGround() + "; the action bar's last lines: " + recentActionBar()
                        + ")")) {
            skyFrom = ticksInWorld;
        }
        if (skyFrom >= 0 && ticksInWorld == skyFrom + 20) {
            shot(minecraft, "rukongai_sky");
        }
    }

    /** The check of the death beat: a new player must wake at a Rukongai home, away from where it died, and be told so. */
    private static void checkWaking(Minecraft minecraft, LocalPlayer player) {
        // From the kill: the server draws a home (a column or more made, about a second each) while the client counts
        // on, then the respawn's loading screen, which does not count; the district's line comes within a second of
        // waking. A home within 32 blocks of the death would fail it: about 1 in 450 runs (spec7e 18.12).
        int district = Rukongai.district(player.getBlockX(), player.getBlockZ());
        double moved = horizontalDistance(player.position(), diedAt);
        expectWithin(minecraft, 7890, 8200, () -> wokeAt >= 0 && player != killed && player.isAlive()
                        && minecraft.level.dimension() == BleachWorlds.SOUL_SOCIETY && player.onGround()
                        && moved >= 32.0 && district >= 1 && district <= SeireiteiPlan.DISTRICTS && actionBarAt >= wokeAt
                        && actionBarShows(Rukongai.placeName(player.getBlockX(), player.getBlockZ())),
                "the soul never woke as a new player at a Rukongai home with its district named (woken " + (wokeAt >= 0)
                        + ", in " + minecraft.level.dimension().location() + " at " + player.position() + ", "
                        + Math.round(moved) + " blocks from where it died, district " + district
                        + "; the action bar's last lines: " + recentActionBar() + ")");
    }

    /** The check of the blocks beat: Hueco Mundo's five blocks must reach the client where they were set down. */
    private static void checkHuecoMundoBlocks(Minecraft minecraft) {
        // The commands run on the server's next tick, and the changed blocks reach the client a tick or two later.
        expectWithin(minecraft, 8212, 8228, () -> huecoMundoBlocksShown(minecraft),
                "Hueco Mundo's five blocks never reached the client in their row before the soul (it stands at "
                        + minecraft.player.position() + ", the row 3 blocks south of " + blocksAt + ")");
    }

    /** Hueco Mundo's five blocks, in the order the blocks beat sets them down from west to east. */
    private static List<Block> huecoMundoBlocks() {
        return List.of(ModBlocks.WHITE_SAND.get(), ModBlocks.WHITE_SANDSTONE.get(), ModBlocks.SMOOTH_WHITE_SANDSTONE.get(),
                ModBlocks.HUECO_QUARTZ.get(), ModBlocks.HUECO_QUARTZ_BRICKS.get());
    }

    /** Whether the client holds Hueco Mundo's five blocks in their row, 3 blocks south of where the soul stood. */
    private static boolean huecoMundoBlocksShown(Minecraft minecraft) {
        if (blocksAt == null) {
            return false;
        }
        List<Block> blocks = huecoMundoBlocks();
        for (int i = 0; i < blocks.size(); i++) {
            if (!minecraft.level.getBlockState(blocksAt.offset(i - 2, 0, 3)).is(blocks.get(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * The checks of the trip to Hueco Mundo by Garganta, each window from the step it follows: the tear in Seireitei, on
     * Hueco Mundo's level ground, the tear there, and home again.
     */
    private static void checkHuecoMundo(Minecraft minecraft, LocalPlayer player) {
        // The tear's line comes back a tick or two after the press reaches the server, after the place line.
        expectWithin(minecraft, 8432, 8450, () -> actionBarShows(Component.translatable("message.bleach.garganta.turning")),
                "in Seireitei, holding the Gate key never tore at the air (the action bar's last lines: "
                        + recentActionBar() + ")");
        expectWithin(minecraft, 8453, 8474, () -> riftAhead(minecraft, player),
                "the torn air never opened a Garganta 1.8 blocks south of the Arrancar in Seireitei (the action bar's"
                        + " last lines: " + recentActionBar() + ")");
        // The sky is chosen as the client makes the level on arrival, and the moon reads the day time sent with it.
        expectWithin(minecraft, 8480, 8660, () -> minecraft.level.dimension() == BleachWorlds.HUECO_MUNDO
                        && player.onGround() && Math.abs(player.getY() - HuecoMundoPlan.LEVEL_Y) < 0.01
                        && horizontalDistance(player.position(), new Vec3(HUECO_MUNDO_X, 0.0, HUECO_MUNDO_Z)) < 0.5
                        && minecraft.level.getBlockState(player.blockPosition().below()).is(ModBlocks.WHITE_SAND.get())
                        && minecraft.level.effects() instanceof HuecoMundoEffects
                        && Float.isNaN(minecraft.level.effects().getCloudHeight())
                        && MoonPhases.opposite(minecraft.level.getMoonPhase()) == MoonPhases.FULL,
                "the Garganta never stood the player on white sand on Las Noches' level ground at y 96, under Hueco Mundo's"
                        + " cloudless sky with the moon full (it is in " + minecraft.level.dimension().location() + " at "
                        + player.position() + ", under " + minecraft.level.effects().getClass().getSimpleName()
                        + " in moon phase " + minecraft.level.getMoonPhase() + "; the action bar's last lines: "
                        + recentActionBar() + ")");
        expectWithin(minecraft, 8812, 8830, () -> actionBarShows(Component.translatable("message.bleach.garganta.turning")),
                "on Las Noches' level ground, holding the Gate key never tore at the air (the action bar's last lines: "
                        + recentActionBar() + ")");
        expectWithin(minecraft, 8833, 8854, () -> riftAhead(minecraft, player),
                "the torn air never opened a Garganta 1.8 blocks south of the Arrancar in Hueco Mundo (the action bar's"
                        + " last lines: " + recentActionBar() + ")");
        // Home to the bottom centre of the block the third gate was taken from, 2 blocks south of the first gate's.
        Vec3 home = gargantaHome();
        expectWithin(minecraft, 8873, 8970, () -> minecraft.level.dimension() == Level.OVERWORLD && player.isAlive()
                        && player.onGround() && horizontalDistance(player.position(), home) < 0.01
                        && Math.abs(player.getY() - home.y) < 0.01,
                "the Garganta never brought the Arrancar home to where it last left the Overworld (it is in "
                        + minecraft.level.dimension().location() + " at " + player.position() + ", not at " + home + ")");
    }

    /**
     * The checks of the Gate of Hell, each window a tick after the last, so it is open when its server step can first
     * show: the third Shrieker reaching the client, then cut down by the soul's own Getsuga Tenshō on the server; the Gate
     * risen behind it, the body held for it; the shot as the body is drawn in along the blade, with the soul credited once
     * and no soul rising; and the body gone. The last three hold the clock before their last tick for a late server.
     */
    private static void checkHellGate(Minecraft minecraft, SoulData soul) {
        if (expectWithin(minecraft, HELL_GATE_AT + 2, HELL_GATE_AT + 35, () -> nearest(minecraft, Shrieker.class,
                        SUMMONED_RANGE, shrieker -> shrieker.isAlive() && !ClientSouls.isHiddenFromViewer(shrieker)) != null,
                "the third Shrieker never reached the Shinigami's client unhidden")) {
            purifiedBefore = soul.hunt().purified();
            // Set on the soul, so its target is the soul whose Getsuga Tenshō cuts it down.
            onServerShrieker(minecraft, shrieker -> shrieker.hurt(new DamageSource(shrieker.level().registryAccess()
                    .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(GetsugaTensho.DAMAGE_TYPE),
                    shrieker.getTarget()), 1000.0F));
        }
        if (expectWithin(minecraft, HELL_GATE_AT + 3, HELL_GATE_AT + 65, () -> gateRose(minecraft),
                "no Gate of Hell rose unhidden on the Shinigami's client, or its Shrieker was not held for it")) {
            HellGate gate = nearest(minecraft, HellGate.class, SUMMONED_RANGE, seen -> true);
            // Its middle, so the whole of it, doorway, blade and body, is in the shot.
            look(minecraft, gate.position().add(0.0, HellGate.HEIGHT * gate.scale() * 0.5, 0.0));
        }
        if (expectWithin(minecraft, HELL_GATE_AT + 4, HELL_GATE_AT + 110, () -> gateDraws(minecraft),
                "the Gate of Hell never drew its body in on the Shinigami's client")) {
            minecraft.getToasts().clear();
            shot(minecraft, "hell_gate");
            expect(minecraft, soul.hunt().purified() == purifiedBefore + 1,
                    "the Gate's Shrieker counted " + (soul.hunt().purified() - purifiedBefore) + " purified, not 1");
            expect(minecraft, nearest(minecraft, PlusSpirit.class, SUMMONED_RANGE, PlusSpirit::isDeparting) == null,
                    "a soul rose from the Shrieker the Gate of Hell took");
        }
        expectWithin(minecraft, HELL_GATE_AT + 5, HELL_GATE_AT + 118, () -> gateTook(minecraft),
                "the Gate of Hell never took its Shrieker on the Shinigami's client");
    }

    /** Whether the cut Shrieker is seen and a Gate of Hell has risen unhidden, the body held for it, whole and upright. */
    private static boolean gateRose(Minecraft minecraft) {
        return windowsPassed.contains(HELL_GATE_AT + 2)
                && nearest(minecraft, HellGate.class, SUMMONED_RANGE, gate -> !ClientSouls.isHiddenFromViewer(gate)) != null
                && nearest(minecraft, Shrieker.class, SUMMONED_RANGE, shrieker -> shrieker.isHellbound()
                        && !shrieker.isPurifying() && shrieker.deathTime == 0) != null;
    }

    /** Whether the risen Gate of Hell is drawing its body in along the blade, before the doors slam. */
    private static boolean gateDraws(Minecraft minecraft) {
        return windowsPassed.contains(HELL_GATE_AT + 3) && nearest(minecraft, HellGate.class, SUMMONED_RANGE,
                gate -> gate.age() >= HellGate.DRAW_AT + 5 && gate.body() != null) != null;
    }

    /** Whether the Gate of Hell, seen drawing its body in, has taken it. */
    private static boolean gateTook(Minecraft minecraft) {
        return windowsPassed.contains(HELL_GATE_AT + 4)
                && nearest(minecraft, Shrieker.class, SUMMONED_RANGE, shrieker -> true) == null;
    }

    /**
     * The checks of the bosses, each window from the step it follows: the Shrieker reaching the client, then gone; then a
     * second, set on the soul on the server, its leeches clinging at the soul's back, its ring, the shot of it a few ticks
     * on, and the two gone once it is killed. Each of these last opens a tick after the window whose pass sets it going,
     * so it is open when that can first show.
     */
    private static void checkBosses(Minecraft minecraft) {
        if (expectWithin(minecraft, 8982, 9015, () -> nearest(minecraft, Shrieker.class, SUMMONED_RANGE,
                        shrieker -> shrieker.isAlive() && !ClientSouls.isHiddenFromViewer(shrieker)) != null,
                "the summoned Shrieker never reached the Arrancar's client unhidden")) {
            Shrieker shrieker = nearest(minecraft, Shrieker.class, SUMMONED_RANGE, Shrieker::isAlive);
            if (shrieker != null) {
                // Its middle, so the whole of it, wings and all, is in the shot.
                look(minecraft, shrieker.position().add(0.0, shrieker.getBbHeight() * 0.5, 0.0));
            }
        }
        expectWithin(minecraft, 9024, 9060,
                () -> nearest(minecraft, Shrieker.class, SUMMONED_RANGE, Shrieker::isAlive) == null,
                "the Shrieker killed by command still lives");
        // A still Shrieker fights no one by itself: the server sets it on the soul and has it loose its leeches.
        if (expectWithin(minecraft, 9067, 9100, () -> nearest(minecraft, Shrieker.class, SUMMONED_RANGE,
                        shrieker -> shrieker.isAlive() && !ClientSouls.isHiddenFromViewer(shrieker)) != null,
                "the second Shrieker never reached the Arrancar's client unhidden")) {
            Shrieker shrieker = nearest(minecraft, Shrieker.class, SUMMONED_RANGE, Shrieker::isAlive);
            if (shrieker != null) {
                look(minecraft, shrieker.position().add(0.0, shrieker.getBbHeight() * 0.5, 0.0));
            }
            onServerShrieker(minecraft, Shrieker::looseLeeches);
        }
        if (expectWithin(minecraft, 9068, 9145, () -> leechesCling(minecraft),
                "the Shrieker's leeches never all clung, unhidden, at the Arrancar's back on its client")) {
            onServerShrieker(minecraft, Shrieker::startRing);
        }
        if (expectWithin(minecraft, 9069, 9150, () -> windowsPassed.contains(9068) && nearest(minecraft, Shrieker.class,
                        SUMMONED_RANGE, shrieker -> shrieker.isAlive() && shrieker.isRinging()) != null,
                "the Shrieker never rang its tongue on the Arrancar's client")) {
            rangFrom = ticksInWorld;
        }
        // Its raised, forked tongue: the leeches at the soul's back are out of a first-person shot. Killed then, well
        // inside the ring's 30 ticks, so no leech bursts on the soul.
        if (expectWithin(minecraft, 9070, 9160, () -> windowsPassed.contains(9069)
                && ticksInWorld >= rangFrom + RING_SHOT_TICKS, "the ringing Shrieker was never shot")) {
            shot(minecraft, "shrieker_ring");
            command(minecraft, "kill @e[type=bleach:shrieker]");
        }
        expectWithin(minecraft, 9071, 9170, () -> windowsPassed.contains(9070)
                        && nearest(minecraft, Shrieker.class, SUMMONED_RANGE, Shrieker::isAlive) == null
                        && nearest(minecraft, ShriekerLeech.class, SUMMONED_RANGE, Entity::isAlive) == null,
                "the second Shrieker killed by command still lives, or its leeches are still about");
    }

    /**
     * The checks of Grand Fisher's beat: the body and its lure on her stalk reaching the client unhidden, looked at for
     * their shot; her seen cut off by the soul's blade, her body alive, and her stalk withdrawn, for a second shot; then
     * both, killed, gone. The last opens a tick after the window whose pass kills them, so it is open when that shows.
     * Then its ambush's: a lure laid alone reaching the client unhidden with no body, looked at for her shot; struck, her
     * body seen burst out beside her, her on her stalk, looked at between the two for theirs; then both, killed, gone,
     * from the tick after the kill.
     */
    private static void checkGrandFisher(Minecraft minecraft) {
        if (expectWithin(minecraft, GRAND_FISHER_AT + 2, GRAND_FISHER_AT + 35, () -> linkedLure(minecraft) != null,
                "the summoned Grand Fisher and its lure on her stalk never reached the Arrancar's client unhidden")) {
            GrandFisherLure lure = linkedLure(minecraft);
            // At her middle: the girl above the chat, and the body, its mask and the stalk from its brow above her.
            look(minecraft, lure.position().add(0.0, lure.getBbHeight() * 0.5, 0.0));
        }
        // Lying limp where she was cut, her stalk drawn back into the brow of her body, which the blade left whole.
        if (expectWithin(minecraft, GRAND_FISHER_AT + 43, GRAND_FISHER_AT + 80, () -> nearest(minecraft,
                        GrandFisherLure.class, SUMMONED_RANGE, lure -> lure.isAlive() && lure.isSevered()
                                && lure.withdrawn(1.0F) == 1.0F && lure.body() != null && lure.body().isAlive()) != null,
                "the lure the soul's blade struck was never seen cut off, her stalk withdrawn, on the Arrancar's client")) {
            shot(minecraft, "grand_fisher_cut");
            command(minecraft, "kill @e[type=bleach:grand_fisher]");
            command(minecraft, "kill @e[type=bleach:grand_fisher_lure]");
        }
        expectWithin(minecraft, GRAND_FISHER_AT + 44, GRAND_FISHER_AT + 110,
                () -> windowsPassed.contains(GRAND_FISHER_AT + 43)
                        && nearest(minecraft, GrandFisher.class, SUMMONED_RANGE, GrandFisher::isAlive) == null
                        && nearest(minecraft, GrandFisherLure.class, SUMMONED_RANGE, GrandFisherLure::isAlive) == null,
                "Grand Fisher or its cut lure killed by command still lives");
        if (expectWithin(minecraft, GRAND_FISHER_AMBUSH_AT + 2, GRAND_FISHER_AMBUSH_AT + 35,
                () -> waitingLure(minecraft) != null, "the lure laid alone never reached the Shinigami's client unhidden")) {
            GrandFisherLure lure = waitingLure(minecraft);
            look(minecraft, lure.position().add(0.0, lure.getBbHeight() * 0.5, 0.0));
        }
        if (expectWithin(minecraft, GRAND_FISHER_AMBUSH_AT + 43, GRAND_FISHER_AMBUSH_AT + 80,
                () -> linkedLure(minecraft) != null,
                "the body the soul's blow on the lure brought out was never seen beside her on the Shinigami's client")) {
            GrandFisherLure lure = linkedLure(minecraft);
            look(minecraft, lure.position().add(lure.body().position()).scale(0.5).add(0.0, lure.getBbHeight(), 0.0));
        }
        expectWithin(minecraft, GRAND_FISHER_AMBUSH_AT + 83, GRAND_FISHER_AMBUSH_AT + 110,
                () -> windowsPassed.contains(GRAND_FISHER_AMBUSH_AT + 43)
                        && nearest(minecraft, GrandFisher.class, SUMMONED_RANGE, GrandFisher::isAlive) == null
                        && nearest(minecraft, GrandFisherLure.class, SUMMONED_RANGE, GrandFisherLure::isAlive) == null,
                "Grand Fisher or its lure out of the ambush killed by command still lives");
    }

    /**
     * The checks of Tensa Zangetsu, each window from the step it follows: called, then its Getsuga Tenshō, then stepped
     * down by the seal key.
     */
    private static void checkBankai(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (ticksInWorld == BANKAI_AT + 51) {
            coatsDrawn = BankaiCoatLayer.drawnFrames();
        }
        expectWithin(minecraft, BANKAI_AT + 51, BANKAI_AT + 75, () -> inTensaZangetsu(minecraft, player),
                "Tensa Zangetsu never reached the client: the blade in hand in Bankai in its own model, its owner"
                        + " quickened and its coat drawn on him");
        if (expectWithin(minecraft, BANKAI_AT + 92, BANKAI_AT + 110, () -> !VisoredLogic.isMasked(soul) && nearest(minecraft,
                        GetsugaTensho.class, 48.0, crescent -> crescent.isBlack() && crescent.age() >= 2) != null,
                "Tensa Zangetsu's Getsuga Tenshō never reached the client as the black one with no mask on")) {
            shot(minecraft, "tensa_zangetsu_getsuga");
        }
        expectWithin(minecraft, BANKAI_AT + 101, BANKAI_AT + 118,
                () -> windowsPassed.contains(BANKAI_AT + 51) && steppedDown(player),
                "the seal key never stepped Tensa Zangetsu down to Shikai on the client, its coat and speed gone");
    }

    /**
     * Whether the soul holds Tensa Zangetsu as its client sees it: its own blade in Bankai in its own model, which the
     * item model's override draws in Tensa Zangetsu's texture, the speed its server put on it, and its coat: worn, in a
     * texture the client has, and drawn since the window opened, which only the camera in front lets it be.
     */
    private static boolean inTensaZangetsu(Minecraft minecraft, LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        return ZanpakutoItem.blade(held).stage() == ZanpakutoStage.BANKAI && modelOf(held) == TENSA_MODEL
                && BankaiLook.worn(player) == BankaiLook.TENSA_ZANGETSU && BankaiCoatLayer.drawnFrames() > coatsDrawn
                && minecraft.getResourceManager().getResource(BankaiCoatLayer.TENSA_ZANGETSU_COAT).isPresent()
                && player.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(BankaiForms.SPEED_ID) != null
                && player.getAttribute(Attributes.ATTACK_SPEED).getModifier(BankaiForms.ATTACK_SPEED_ID) != null
                && minecraft.getItemRenderer().getModel(held, minecraft.level, player, 0).getParticleIcon().contents()
                        .name().equals(BleachMod.id("item/tensa_zangetsu"));
    }

    /**
     * Whether the soul's blade in hand is back in Shikai in Zangetsu's model, with no speed of Bankai's and no coat drawn
     * since this was last asked, which the coat's last frames before the hand changed can put off by a tick.
     */
    private static boolean steppedDown(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        int drawn = BankaiCoatLayer.drawnFrames();
        boolean bare = drawn == coatsDrawn;
        coatsDrawn = drawn;
        return bare && ZanpakutoItem.blade(held).stage() == ZanpakutoStage.SHIKAI && modelOf(held) == SHIKAI_MODEL
                && player.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(BankaiForms.SPEED_ID) == null
                && player.getAttribute(Attributes.ATTACK_SPEED).getModifier(BankaiForms.ATTACK_SPEED_ID) == null;
    }

    /**
     * The checks of Hihiō Zabimaru, each window from the step it follows: called, then its serpent lashed out, then
     * Hikotsu Taihō, then sealed.
     */
    private static void checkHihioZabimaru(Minecraft minecraft, LocalPlayer player) {
        if (ticksInWorld == HIHIO_AT + 51) {
            coatsDrawn = BankaiCoatLayer.drawnFrames();
        }
        expectWithin(minecraft, HIHIO_AT + 51, HIHIO_AT + 75, () -> inHihioZabimaru(minecraft, player),
                "Hihiō Zabimaru never reached the client: the blade in hand in Bankai in its own model, its owner's"
                        + " reach lengthened and its pelt drawn on him");
        // Shot once it is all the way out, four ticks after it leaves the hand.
        if (expectWithin(minecraft, HIHIO_AT + 82, HIHIO_AT + 95, () -> ZabimaruLashRenderer.serpentFrames() > serpentsDrawn
                        && nearest(minecraft, ZabimaruLash.class, 24.0, lash -> lash.isSerpent() && lash.age() >= 4) != null,
                "Hihiō Zabimaru's serpent never lashed out on the client in bone at a blow eight blocks off")) {
            shot(minecraft, "hihio_zabimaru_serpent");
        }
        // The lash's serpent is back by then, so one out now is the blast's. CeroBeam.trace keeps the colour bare of
        // alpha, 0xRRGGBB, as it is written here.
        if (expectWithin(minecraft, HIHIO_AT + 97, HIHIO_AT + 104, () -> nearest(minecraft, CeroBeam.class, 48.0,
                        beam -> beam.isFired() && beam.colour() == HIHIO_COLOUR) != null
                        && nearest(minecraft, ZabimaruLash.class, 24.0, ZabimaruLash::isSerpent) != null,
                "Hihiō Zabimaru's Hikotsu Taihō never reached the client as a red beam from its serpent's head")) {
            shot(minecraft, "hikotsu_taiho");
        }
        expectWithin(minecraft, HIHIO_AT + 106, HIHIO_AT + 118, () -> windowsPassed.contains(HIHIO_AT + 51)
                        && sealedZabimaru(minecraft, player),
                "the seal key never sealed Hihiō Zabimaru on the client, its reach and its serpent gone");
    }

    /**
     * Whether the soul holds Hihiō Zabimaru as its client sees it: its own blade in Bankai in its own model, which the
     * item model's override draws in Hihiō Zabimaru's texture, the reach its server put on it, and its pelt: worn, in a
     * texture the client has, and drawn since the window opened.
     */
    private static boolean inHihioZabimaru(Minecraft minecraft, LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        return ZanpakutoItem.blade(held).stage() == ZanpakutoStage.BANKAI && modelOf(held) == HIHIO_MODEL
                && BankaiLook.worn(player) == BankaiLook.HIHIO_ZABIMARU && BankaiCoatLayer.drawnFrames() > coatsDrawn
                && minecraft.getResourceManager().getResource(BankaiCoatLayer.HIHIO_ZABIMARU_PELT).isPresent()
                && player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).getModifier(BankaiForms.SERPENT_REACH_ID) != null
                && minecraft.getItemRenderer().getModel(held, minecraft.level, player, 0).getParticleIcon().contents()
                        .name().equals(BleachMod.id("item/hihio_zabimaru"));
    }

    /**
     * Whether the soul's blade in hand is sealed Zabimaru again, with no reach of the serpent's, no serpent out and no
     * pelt drawn since this was last asked.
     */
    private static boolean sealedZabimaru(Minecraft minecraft, LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        int drawn = BankaiCoatLayer.drawnFrames();
        boolean bare = drawn == coatsDrawn;
        coatsDrawn = drawn;
        return bare && ZanpakutoItem.blade(held).stage() == ZanpakutoStage.SEALED && modelOf(held) == ZABIMARU_SEALED_MODEL
                && player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).getModifier(BankaiForms.SERPENT_REACH_ID) == null
                && nearest(minecraft, ZabimaruLash.class, 32.0, lash -> true) == null;
    }

    /**
     * The checks of the spirits' beat: Zangetsu out, drawn in his own skin with his cleaver, then gone; then Zabimaru out,
     * drawn with its snake at its back, then gone.
     */
    private static void checkSpirits(Minecraft minecraft) {
        if (expectWithin(minecraft, SPIRITS_AT + 2, SPIRITS_AT + 40, () -> zangetsuOut(minecraft),
                "Zangetsu never came out on the client, drawn in his own skin with his cleaver")) {
            shot(minecraft, "zangetsu_spirit");
        }
        expectWithin(minecraft, SPIRITS_AT + 46, SPIRITS_AT + 58, () -> spiritGone(minecraft, ZangetsuSpirit.class),
                "Zangetsu still stood on the client after he had gone");
        if (expectWithin(minecraft, SPIRITS_AT + 62, SPIRITS_AT + 100, () -> zabimaruOut(minecraft),
                "Zabimaru never came out on the client as the baboon, its snake at its back with the id after its own")) {
            shot(minecraft, "zabimaru_spirit");
        }
        expectWithin(minecraft, SPIRITS_AT + 106, SPIRITS_AT + 118, () -> spiritGone(minecraft, ZabimaruSpirit.class),
                "Zabimaru still stood on the client after it had gone");
    }

    /** The checks of the blades' beat: its row stands; the petals fly, then the ice dragon; and all is put away. */
    private static void checkPetals(Minecraft minecraft, LocalPlayer player) {
        expectWithin(minecraft, PETALS_AT + 2, PETALS_AT + 59, () -> rowStands(minecraft),
                "the row of blades never stood on the client, each drawn in a picture of its own");
        if (expectWithin(minecraft, PETALS_AT + 36, PETALS_AT + 58, () -> petalsFly(minecraft, player),
                "Senbonzakura's petals never flew on the client from a bare hilt in the soul's hand")) {
            shot(minecraft, "blades");
        }
        if (expectWithin(minecraft, PETALS_AT + 61, PETALS_AT + 81, () -> IceDragonRenderer.longest
                == IceDragonRenderer.SEGMENTS, "the ice dragon was never drawn at its whole length on the client")) {
            shot(minecraft, "ice_dragon");
        }
        expectWithin(minecraft, PETALS_AT + 84, PETALS_AT + 87, () -> putAway(minecraft, player),
                "the seal key never sealed Senbonzakura on the client, the row of blades gone");
    }

    private static boolean putAway(Minecraft minecraft, LocalPlayer player) {
        return count(minecraft, ArmorStand.class, 32.0) == 0 && modelOf(player.getMainHandItem()) == SENBONZAKURA;
    }

    /**
     * The checks of Senbonzakura Kageyoshi's beat: his spirit out, drawn in its own skin with its sword sealed, and gone;
     * his Bankai called, no blade in his hand, his bare arm before the soul's own eyes; his petals out; and sealed.
     */
    private static void checkKageyoshi(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, KAGEYOSHI_AT + 2, KAGEYOSHI_AT + 21, () -> personOut(minecraft, SENBONZAKURA),
                "Senbonzakura's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "senbonzakura_spirit");
        }
        if (expectWithin(minecraft, KAGEYOSHI_AT + 29, KAGEYOSHI_AT + 35, () -> inKageyoshi(minecraft, player),
                "Senbonzakura Kageyoshi never reached the client: the blade in Bankai in its own model")) {
            shot(minecraft, "senbonzakura_kageyoshi");
        }
        if (expectWithin(minecraft, KAGEYOSHI_AT + 39, KAGEYOSHI_AT + 50, () -> cloudsFly(minecraft, player),
                "Senbonzakura Kageyoshi's petals never flew on the client")) {
            shot(minecraft, "kageyoshi_petals");
        }
        expectWithin(minecraft, KAGEYOSHI_AT + 52, KAGEYOSHI_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && windowsPassed.contains(KAGEYOSHI_AT + 29) && modelOf(player.getMainHandItem()) == SENBONZAKURA,
                "Senbonzakura's spirit still stood on the client, or the seal key never sealed his Bankai");
    }

    /** The checks of Hyōrinmaru's beat: his dragon out, drawn, and gone; his Bankai in the soul's hand; and sealed. */
    private static void checkHyorinmaru(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, HYORINMARU_AT + 2, HYORINMARU_AT + 25, () -> dragonOut(minecraft),
                "Hyōrinmaru himself never came out on the client, or was never drawn")) {
            shot(minecraft, "hyorinmaru_spirit");
        }
        if (expectWithin(minecraft, HYORINMARU_AT + 33, HYORINMARU_AT + 45, () -> inDaiguren(player),
                "Daiguren Hyōrinmaru never reached the client: the blade in Bankai in its own model, and the wings drawn")) {
            shot(minecraft, "daiguren_hyorinmaru");
        }
        expectWithin(minecraft, HYORINMARU_AT + 47, HYORINMARU_AT + 56, () -> spiritGone(minecraft, DragonSpirit.class)
                        && windowsPassed.contains(HYORINMARU_AT + 33) && modelOf(player.getMainHandItem()) == HYORINMARU,
                "Hyōrinmaru's dragon still hung on the client, or the seal key never sealed his Bankai");
    }

    /** The checks of Sode no Shirayuki's beat, as Hyōrinmaru's: her spirit; her Bankai's blade, robe and price; sealed. */
    private static void checkShirayuki(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, SHIRAYUKI_AT + 2, SHIRAYUKI_AT + 25, () -> personOut(minecraft, SHIRAYUKI),
                "Sode no Shirayuki's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "sode_no_shirayuki_spirit");
        }
        if (expectWithin(minecraft, SHIRAYUKI_AT + 33, SHIRAYUKI_AT + 45, () -> inHakka(minecraft, player),
                "Hakka no Togame never reached the client: the blade in Bankai in its own model, and the robe drawn")) {
            shot(minecraft, "hakka_no_togame");
        }
        expectWithin(minecraft, SHIRAYUKI_AT + 48, SHIRAYUKI_AT + 80, () -> thaws(player),
                "Hakka no Togame's white-out never fell, or its cold did not slow the soul on its client");
        expectWithin(minecraft, SHIRAYUKI_AT + 82, SHIRAYUKI_AT + 86, () -> spiritGone(minecraft, PersonSpirit.class)
                        && !thaws(player) && modelOf(player.getMainHandItem()) == SHIRAYUKI,
                "Sode no Shirayuki's spirit still stood on the client, or the seal key never sealed her Bankai and its cold");
    }

    /** The checks of Shinsō's beat, as Senbonzakura's: his spirit; his Bankai's blade in hand, then run out; and sealed. */
    private static void checkKamishini(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, KAMISHINI_AT + 2, KAMISHINI_AT + 21, () -> personOut(minecraft, SHINSO),
                "Shinsō's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "shinso_spirit");
        }
        if (expectWithin(minecraft, KAMISHINI_AT + 39, KAMISHINI_AT + 50, () -> runsOut(minecraft, player),
                "Kamishini no Yari never ran out on the client, its blade in hand in its own model")) {
            shot(minecraft, "kamishini_no_yari");
        }
        expectWithin(minecraft, KAMISHINI_AT + 52, KAMISHINI_AT + 66, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, LongBlade.class, 64.0, blade -> true) == null
                        && modelOf(player.getMainHandItem()) == SHINSO,
                "Shinsō's spirit or his long blade still stood on the client, or the seal key never sealed his Bankai");
    }

    /** The checks of Ashisogi Jizō's beat, as Shinsō's: his spirit; the great caterpillar of his Bankai; and both gone. */
    private static void checkKonjiki(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, KONJIKI_AT + 2, KONJIKI_AT + 21, () -> personOut(minecraft, ASHISOGI),
                "Ashisogi Jizō's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "ashisogi_jizo_spirit");
        }
        if (expectWithin(minecraft, KONJIKI_AT + 33, KONJIKI_AT + 45, () -> konjikiOut(minecraft, player),
                "Konjiki Ashisogi Jizō never came up on the client, drawn, with its blade in hand in its own model")) {
            shot(minecraft, "konjiki_ashisogi_jizo");
        }
        expectWithin(minecraft, KONJIKI_AT + 47, KONJIKI_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, Konjiki.class, 64.0, each -> true) == null
                        && modelOf(player.getMainHandItem()) == ASHISOGI,
                "Ashisogi Jizō's spirit or Konjiki still stood on the client, or the seal key never sealed his Bankai");
    }

    private static boolean konjikiOut(Minecraft minecraft, LocalPlayer player) {
        return nearest(minecraft, Konjiki.class, 16.0, each -> true) != null && KonjikiRenderer.drawnFrames() > 0
                && modelOf(player.getMainHandItem()) == KONJIKI;
    }

    /** The checks of Ryūjin Jakka's beat, as Shinsō's: his spirit; his Bankai's blade in hand, and its cut; and both gone. */
    private static void checkZanka(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, ZANKA_AT + 2, ZANKA_AT + 21, () -> personOut(minecraft, RYUJIN),
                "Ryūjin Jakka's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "ryujin_jakka_spirit");
        }
        if (expectWithin(minecraft, ZANKA_AT + 33, ZANKA_AT + 45, () -> cuts(minecraft, player),
                "Zanka no Tachi never cut on the client, its blade in hand in its own model")) {
            shot(minecraft, "zanka_no_tachi");
        }
        expectWithin(minecraft, ZANKA_AT + 47, ZANKA_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && modelOf(player.getMainHandItem()) == RYUJIN,
                "Ryūjin Jakka's spirit still stood on the client, or the seal key never sealed his Bankai");
    }

    /** The checks of Kazeshini's beat, as Shinsō's: his spirit; the sun of chains over his Bankai; and both gone. */
    private static void checkKojo(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, KOJO_AT + 2, KOJO_AT + 21, () -> personOut(minecraft, KAZESHINI),
                "Kazeshini's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "kazeshini_spirit");
        }
        if (expectWithin(minecraft, KOJO_AT + 33, KOJO_AT + 45, () -> sunOut(minecraft, player),
                "the black sun of Fushi no Kōjō never hung over the soul on the client, drawn, with its blade in its own model")) {
            shot(minecraft, "fushi_no_kojo");
        }
        expectWithin(minecraft, KOJO_AT + 47, KOJO_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, BlackSun.class, 64.0, each -> true) == null
                        && modelOf(player.getMainHandItem()) == KAZESHINI,
                "Kazeshini's spirit or his black sun still stood on the client, or the seal key never sealed his Bankai");
    }

    /** The checks of Katen Kyōkotsu's beat, as Shinsō's: her spirit; the blades of Karamatsu Shinjū in hand; and both gone. */
    private static void checkPlay(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, PLAY_AT + 2, PLAY_AT + 21, () -> personOut(minecraft, KATEN),
                "Katen Kyōkotsu's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "katen_kyokotsu_spirit");
        }
        if (expectWithin(minecraft, PLAY_AT + 33, PLAY_AT + 45, () -> modelOf(player.getMainHandItem()) == KATEN + 2,
                "Karamatsu Shinjū never came to hand on the client in its own model")) {
            shot(minecraft, "karamatsu_shinju");
        }
        expectWithin(minecraft, PLAY_AT + 47, PLAY_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && modelOf(player.getMainHandItem()) == KATEN,
                "Katen Kyōkotsu's spirit still stood on the client, or the seal key never sealed her Bankai");
    }

    /** The checks of Hōzukimaru's beat, as Shinsō's: his spirit; the axe of his Bankai on its way round; and both gone. */
    private static void checkDragon(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, DRAGON_AT + 2, DRAGON_AT + 21, () -> personOut(minecraft, HOZUKIMARU),
                "Hōzukimaru's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "hozukimaru_spirit");
        }
        if (expectWithin(minecraft, DRAGON_AT + 33, DRAGON_AT + 45, () -> axeOut(minecraft, player),
                "Ryūmon Hōzukimaru's axe never went round the soul on the client, drawn, with its blade in its own model")) {
            shot(minecraft, "ryumon_hozukimaru");
        }
        expectWithin(minecraft, DRAGON_AT + 47, DRAGON_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, RyumonAxe.class, 64.0, each -> true) == null
                        && modelOf(player.getMainHandItem()) == HOZUKIMARU,
                "Hōzukimaru's spirit or his axe was still there on the client, or the seal key never sealed his Bankai");
    }

    /** The checks of Tenken's beat, as Shinsō's: his spirit; the giant of his Bankai as it sweeps its sword; and both gone. */
    private static void checkGiant(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, GIANT_AT + 2, GIANT_AT + 21, () -> personOut(minecraft, TENKEN),
                "Tenken's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "tenken_spirit");
        }
        if (expectWithin(minecraft, GIANT_AT + 33, GIANT_AT + 45, () -> giantSweeps(minecraft, player),
                "Kokujō Tengen Myō'ō never swept its sword on the client, drawn, with its wielder's blade in its own model")) {
            shot(minecraft, "kokujo_tengen_myoo");
        }
        expectWithin(minecraft, GIANT_AT + 47, GIANT_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, Myoo.class, 64.0, each -> true) == null
                        && modelOf(player.getMainHandItem()) == TENKEN,
                "Tenken's spirit or his giant still stood on the client, or the seal key never sealed his Bankai");
    }

    private static boolean giantSweeps(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == TENKEN + 2 && MyooRenderer.frames() > 0
                && nearest(minecraft, Myoo.class, 16.0, giant -> giant.form() == Myoo.Form.WHOLE
                && giant.way() == Myoo.Blow.SWEEP && giant.owner() == player) != null;
    }

    /** The checks of Suzumushi's beat, as Shinsō's: its spirit; the dome of its Bankai, seen from within; and both gone. */
    private static void checkDome(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, DOME_AT + 2, DOME_AT + 21, () -> personOut(minecraft, SUZUMUSHI),
                "Suzumushi's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "suzumushi_spirit");
        }
        if (expectWithin(minecraft, DOME_AT + 33, DOME_AT + 45, () -> domeUp(minecraft, player),
                "Enma Kōrogi's dome never stood on the client, drawn, with its wielder's blade in its own model")) {
            shot(minecraft, "enma_korogi");
        }
        expectWithin(minecraft, DOME_AT + 47, DOME_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, KorogiDome.class, 64.0, each -> true) == null
                        && modelOf(player.getMainHandItem()) == SUZUMUSHI,
                "Suzumushi's spirit or its dome still stood on the client, or the seal key never sealed his Bankai");
    }

    private static boolean domeUp(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == SUZUMUSHI + 2 && KorogiDomeRenderer.frames() > 0
                && nearest(minecraft, KorogiDome.class, 16.0, dome -> dome.owner() == player
                && dome.age() >= KorogiDome.RISES) != null;
    }

    /** The checks of Sakanade's beat, as Shinsō's: its spirit; the flower of its Bankai, about the soul; and both gone. */
    private static void checkFlower(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, FLOWER_AT + 2, FLOWER_AT + 21, () -> personOut(minecraft, SAKANADE),
                "Sakanade's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "sakanade_spirit");
        }
        if (expectWithin(minecraft, FLOWER_AT + 33, FLOWER_AT + 45, () -> flowerUp(minecraft, player),
                "The flower of Sakanade's Bankai never opened on the client, drawn, with its wielder's blade in its own model")) {
            shot(minecraft, "happo_fusagari");
        }
        expectWithin(minecraft, FLOWER_AT + 47, FLOWER_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, TreasureFlower.class, 64.0, each -> true) == null
                        && modelOf(player.getMainHandItem()) == SAKANADE,
                "Sakanade's spirit or its flower still stood on the client, or the seal key never sealed its Bankai");
    }

    private static boolean flowerUp(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == SAKANADE + 2 && TreasureFlowerRenderer.frames() > 0
                && nearest(minecraft, TreasureFlower.class, 8.0, flower -> flower.owner() == player
                && flower.age() >= TreasureFlower.OPENS / 2) != null;
    }

    /** The checks of Kinshara's beat, as Shinsō's: its spirit; the dancers of its Bankai, about the soul; and both gone. */
    private static void checkTroupe(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, TROUPE_AT + 2, TROUPE_AT + 21, () -> personOut(minecraft, KINSHARA),
                "Kinshara's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "kinshara_spirit");
        }
        if (expectWithin(minecraft, TROUPE_AT + 33, TROUPE_AT + 45, () -> troupeUp(minecraft, player),
                "The dancers of Kinshara's Bankai never came out on the client, drawn, with its wielder's baton in its own model")) {
            shot(minecraft, "kinshara_butodan");
        }
        expectWithin(minecraft, TROUPE_AT + 47, TROUPE_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && nearest(minecraft, DeathTroupe.class, 64.0, each -> true) == null
                        && modelOf(player.getMainHandItem()) == KINSHARA,
                "Kinshara's spirit or its dancers still stood on the client, or the seal key never sealed its Bankai");
    }

    private static boolean troupeUp(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == KINSHARA + 2 && DeathTroupeRenderer.frames() > 0
                && nearest(minecraft, DeathTroupe.class, 8.0, troupe -> troupe.owner() == player
                && troupe.dancer(0, 1.0F) != null) != null;
    }

    /** The checks of Tachikaze's beat, as Shinsō's: its spirit; its Bankai, a blade on either fist; and both gone. */
    private static void checkFists(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, FISTS_AT + 2, FISTS_AT + 21, () -> personOut(minecraft, TACHIKAZE),
                "Tachikaze's spirit never came out on the client, drawn in its own skin with its sealed sword")) {
            shot(minecraft, "tachikaze_spirit");
        }
        if (expectWithin(minecraft, FISTS_AT + 33, FISTS_AT + 45, () -> fistsUp(minecraft, player),
                "Tachikaze's Bankai never came out on the client, a knuckle blade of its own model on either fist")) {
            shot(minecraft, "tekken_tachikaze");
        }
        expectWithin(minecraft, FISTS_AT + 47, FISTS_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && modelOf(player.getMainHandItem()) == TACHIKAZE,
                "Tachikaze's spirit or its blades still stood on the client, or the seal key never sealed its Bankai");
    }

    /** The same of a sword that the soul made up: its spirit in the soul's own skin, and its wings. */
    private static void checkOwn(Minecraft minecraft, LocalPlayer player) {
        int sealed = OwnSwords.model(SwordDesign.Shape.KATANA, SwordDesign.Guard.CROSS), great = OwnSwords.GREAT
                + OwnSwords.model(SwordDesign.Shape.FEATHER, SwordDesign.Guard.CROSS);
        if (expectWithin(minecraft, OWN_AT + 2, OWN_AT + 21, () -> {
            PersonSpirit person = nearest(minecraft, PersonSpirit.class, 16.0, spirit -> true);
            return person != null && PersonSpiritRenderer.drawnFrames() > spiritsDrawn && modelOf(person.getMainHandItem()) == sealed
                    && person.shown().map(OwnSwords::soulOf).equals(Optional.of(player.getUUID()));
        }, "the spirit of a sword of the soul's own never came out on the client, with that sword sealed")) {
            shot(minecraft, "own_spirit");
        }
        if (expectWithin(minecraft, OWN_AT + 33, OWN_AT + 45, () -> modelOf(player.getMainHandItem()) == great && OwnBankaiLayer.drawn > 0,
                "the Bankai of a sword of the soul's own never came out on the client, with its wings")) {
            shot(minecraft, "own_bankai");
        }
        expectWithin(minecraft, OWN_AT + 47, OWN_AT + 56, () -> spiritGone(minecraft, PersonSpirit.class)
                        && modelOf(player.getMainHandItem()) == sealed,
                "the spirit of the soul's own sword still stood on the client, or the seal key never sealed its Bankai");
    }

    private static boolean fistsUp(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == TACHIKAZE + 2 && BankaiLook.worn(player) == BankaiLook.TEKKEN_TACHIKAZE
                && PairedBlades.other(player, player.getOffhandItem()) == player.getMainHandItem();
    }

    private static boolean axeOut(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == HOZUKIMARU + 2 && RyumonAxeRenderer.frames() > 0
                && nearest(minecraft, RyumonAxe.class, 16.0, axe -> axe.isSwung() && axe.owner() == player) != null;
    }

    private static boolean sunOut(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == KAZESHINI + 2 && BlackSunRenderer.frames() > 0
                && nearest(minecraft, BlackSun.class, 16.0, sun -> sun.wearer() == player) != null;
    }

    private static boolean cuts(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == ZANKA
                && nearest(minecraft, CeroBeam.class, 16.0, each -> true) != null;
    }

    /** Whether the soul holds Shinsō's Bankai, and its blade is out before it, longer than any other blade, and drawn. */
    private static boolean runsOut(Minecraft minecraft, LocalPlayer player) {
        LongBlade out = nearest(minecraft, LongBlade.class, 64.0, blade -> blade.owner() == player);
        return out != null && out.distanceTo(player) > 8.0F && LongBladeRenderer.frames() > 0
                && minecraft.getItemRenderer().getModel(player.getMainHandItem(), minecraft.level, player, 0)
                        .getParticleIcon().contents().name().equals(BleachMod.id("item/kamishini_no_yari"));
    }

    /**
     * The checks of a seat in the Gotei 13: its row for the soul screen, which opens then, and after it the row of a
     * Shinigami without a division.
     */
    private static void checkGotei(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, GOTEI_AT + 1, GOTEI_AT + 6, () -> place(player).equals("Sixth Division, Ninth Seat"),
                "the soul's seat in the Gotei 13 never reached its client")) {
            minecraft.setScreen(new SoulStatsScreen());
        }
        expectWithin(minecraft, GOTEI_AT + 12, GOTEI_AT + 14, () -> place(player)
                        .equals(Component.translatable("screen.bleach.soul.gotei.none").getString()),
                "a soul that left its division was not told on the soul screen where to ask for one");
    }

    /** The checks of a division's officer: drawn and felt with the Sense key, then spoken to by the soul, his dialogue on its screen, then gone. */
    private static void checkOfficer(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, OFFICER_AT + 2, OFFICER_AT + 14, () -> officerDrawn(minecraft)
                        && SenseKeys.marked(nearest(minecraft, DivisionOfficer.class, 6.0, Entity::isAlive)) == SoulKind.SHINIGAMI,
                "the Sixth Division's officer never reached the client, was not drawn in a skin of his own, or the Sense key"
                        + " never marked him as a Shinigami")) {
            shot(minecraft, "division_officer");
            minecraft.gameMode.interact(player, nearest(minecraft, DivisionOfficer.class, 6.0, Entity::isAlive),
                    InteractionHand.MAIN_HAND);
        }
        expectWithin(minecraft, OFFICER_AT + 15, OFFICER_AT + 26, () -> greets(minecraft, "officer"),
                "talking to the officer did not open his dialogue, with his greeting to a Shinigami of no division");
        expectWithin(minecraft, OFFICER_AT + 33, OFFICER_AT + 44, () -> spiritGone(minecraft, DivisionOfficer.class),
                "the officer killed by command still stood on the client");
    }

    /** The checks of a lieutenant's badge: drawn on the soul's own arm, and drawn no more once it has left its division. */
    private static void checkBadge(Minecraft minecraft, LocalPlayer player) {
        expectWithin(minecraft, BADGE_AT + 2, BADGE_AT + 14, () -> badgeShows(minecraft, player),
                "the Sixth Division's lieutenant never saw the badge drawn on its own arm");
        // Another frame may still have it as the look goes, so it is asked whether one was drawn since the last tick.
        expectWithin(minecraft, BADGE_AT + 18, BADGE_AT + 27, () -> {
            int before = badgesDrawn;
            badgesDrawn = GoteiLayer.drawnFrames();
            return badgesDrawn == before && ClientSouls.appearance(player).goteiLook() == 0;
        }, "a soul that left its division was still drawn with its badge");
    }

    /** Whether the soul's client was told of its post, and has drawn its badge since then in a texture the game has. */
    private static boolean badgeShows(Minecraft minecraft, LocalPlayer player) {
        return ClientSouls.appearance(player).goteiLook() != 0 && GoteiLayer.drawnFrames() > badgesDrawn
                && minecraft.getResourceManager().getResource(GoteiLayer.BADGES).isPresent();
    }

    /** The checks of a captain's haori: drawn on the soul and no badge with it, and not once it has left its division. */
    private static void checkHaori(Minecraft minecraft, LocalPlayer player) {
        expectWithin(minecraft, HAORI_AT + 2, HAORI_AT + 14, () -> haoriShows(minecraft, player),
                "the Sixth Division's captain never saw the haori drawn on itself, or saw a badge with it");
        expectWithin(minecraft, HAORI_AT + 20, HAORI_AT + 31, () -> {
            int before = haoriDrawn;
            haoriDrawn = GoteiLayer.haoriFrames();
            return haoriDrawn == before && ClientSouls.appearance(player).goteiLook() == 0;
        }, "a soul that left its division was still drawn in its haori");
    }

    /** Whether the soul's client has drawn its haori since it was made captain, in a texture the game has, and no badge. */
    private static boolean haoriShows(Minecraft minecraft, LocalPlayer player) {
        return GoteiLayer.haoriFrames() > haoriDrawn && GoteiLayer.drawnFrames() == badgesDrawn
                && minecraft.getResourceManager().getResource(GoteiLook.haori(Division.SIXTH)).isPresent();
    }

    /** The checks of the Captain-Commander: drawn, haori and all, then spoken to by the soul, as an officer is, then gone. */
    private static void checkCommander(Minecraft minecraft, LocalPlayer player) {
        if (expectWithin(minecraft, COMMANDER_AT + 1, COMMANDER_AT + 9, () -> commanderDrawn(minecraft),
                "the Captain-Commander never reached the client, or was not drawn in his skin, beard and haori")) {
            shot(minecraft, "captain_commander");
            minecraft.gameMode.interact(player, nearest(minecraft, DivisionOfficer.class, 6.0, Entity::isAlive),
                    InteractionHand.MAIN_HAND);
        }
        expectWithin(minecraft, COMMANDER_AT + 10, COMMANDER_AT + 17, () -> greets(minecraft, "commander"),
                "talking to the Captain-Commander did not open his dialogue, with his greeting to one of no division");
        expectWithin(minecraft, COMMANDER_AT + 20, COMMANDER_AT + 24, () -> spiritGone(minecraft, DivisionOfficer.class),
                "the Captain-Commander killed by command still stood on the client");
    }

    /** The checks of the two who watch a captain's test: each drawn in a skin of his own once he has come, then both gone. */
    private static void checkWitnesses(Minecraft minecraft) {
        expectWithin(minecraft, WITNESSES_AT + 1, WITNESSES_AT + 9,
                () -> officerDrawn(minecraft, each -> each.person() == DivisionOfficer.Person.KYORAKU),
                "Shunsui Kyōraku never reached the client, or was not drawn in his skin");
        if (expectWithin(minecraft, WITNESSES_AT + 11, WITNESSES_AT + 19,
                () -> officerDrawn(minecraft, each -> each.person() == DivisionOfficer.Person.UKITAKE),
                "Jūshirō Ukitake never reached the client, or was not drawn in his skin")) {
            shot(minecraft, "witnesses");
        }
        expectWithin(minecraft, WITNESSES_AT + 21, WITNESSES_AT + 24, () -> spiritGone(minecraft, DivisionOfficer.class),
                "the two witnesses killed by command still stood on the client");
    }

    /** The checks of the soul out of its body: the body drawn at its feet, the soul shown as out, then neither. */
    private static void checkBody(Minecraft minecraft, LocalPlayer player) {
        expectWithin(minecraft, BODY_AT + 2, BODY_AT + 16, () -> bodyLies(minecraft, player),
                "the body the soul left was not drawn at its feet in its skin, or the soul does not show as out of it in the Shihakushō");
        expectWithin(minecraft, BODY_AT + 20, BODY_AT + 28, () -> backInBody(minecraft, player),
                "the body still lay on the client, or the soul still showed as out, once it was back in");
    }

    /** The checks of Complete Fullbring's look: its armour drawn over whoever drew out its sword, then no longer. */
    private static void checkFullbring(Minecraft minecraft, LocalPlayer player) {
        expectWithin(minecraft, FULLBRING_AT + 5, FULLBRING_AT + 17, () -> inCompleteFullbring(minecraft, player),
                "Complete Fullbring never reached the client: the sword in hand drawn out, and its armour drawn on its owner");
        expectWithin(minecraft, FULLBRING_AT + 19, FULLBRING_AT + 28, () -> outOfFullbring(player),
                "the seal key never took Complete Fullbring's armour off on the client");
    }

    /** The checks of the advanced arts of Hohō and Hakuda: the image Utsusemi leaves, drawn where the soul stood. */
    private static void checkAdvancedArts(Minecraft minecraft, LocalPlayer player) {
        expectWithin(minecraft, ADVANCED_AT + 14, ADVANCED_AT + 28, () -> imageLeft(minecraft, player),
                "a flash step taken sneaking left no image on the client, drawn where the soul had stood");
        expectWithin(minecraft, SENKA_AT + 15, SENKA_AT + 34, () -> steppedBehind(minecraft, player),
                "Senka did not bring the soul behind the villager, looking at its back (the action bar last said "
                        + recentActionBar() + ")");
        expectWithin(minecraft, SHUNKO_AT + 9, SHUNKO_AT + 25,
                () -> ShunkoLayer.shows(player) && ShunkoLayer.drawnFrames() > boltsDrawn && ShunkoLayer.FRAMES.stream()
                        .allMatch(frame -> minecraft.getResourceManager().getResource(frame).isPresent()),
                "Shunkō's lightning was not drawn about the soul");
        expectWithin(minecraft, SHUNKO_AT + 35, SHUNKO_AT + 44, () -> !ShunkoLayer.shows(player),
                "the key never let Shunkō go");
    }

    /** The checks of the Visored's masks: each shape in its turn, and the left half of one, all drawn on the soul. */
    private static void checkMasks(Minecraft minecraft) {
        for (VisoredMask shape : VisoredMask.values()) {
            int at = MASKS_AT + 7 + 6 * shape.ordinal();
            if (expectWithin(minecraft, at, at + 4, () -> SoulLayer.drewVisoredMask(shape, false),
                    "the Visored's mask was not drawn as the " + shape.getSerializedName() + " one")) {
                shot(minecraft, "visored_mask_" + shape.getSerializedName());
            }
        }
        if (expectWithin(minecraft, HALF_MASK_AT + 2, HALF_MASK_AT + 16,
                () -> SoulLayer.drewVisoredMask(VisoredMask.PHARAOH, true),
                "the half mask a Hollow formed was not drawn as half of its host's own")) {
            shot(minecraft, "visored_half_mask_pharaoh");
        }
        // Once the smoke it came in has thinned.
        if (expectWithin(minecraft, WHOLE_AT + 24, WHOLE_AT + 31, () -> FullHollowLayer.drawnFrames() > 0,
                "a Visored's Hollow come out whole was not drawn")) {
            shot(minecraft, "full_hollow");
        }
    }

    /** Whether the soul stands in Hell with its ground loaded, under its own effects and not the Overworld's. */
    /**
     * Whether some kind of sinner has not been drawn yet. Once in many runs none is for as long as the soul stands still,
     * in a world whose other runs draw them at once. So every 5 seconds of the wait the log is told what the client knows
     * of them, and the world's sections are gone through anew, as they are whenever a player takes a few steps.
     */
    private static boolean sinnersLate(Minecraft minecraft) {
        if (TogabitoRenderer.DRAWN.size() == Togabito.Kind.values().length) {
            return false;
        }
        if (++sinnerWaitTicks % 100 == 0) {
            StringBuilder told = new StringBuilder("drawn " + TogabitoRenderer.DRAWN + ", " + minecraft.gameMode.getPlayerMode()
                    + ", screen " + minecraft.screen + ", camera at " + minecraft.gameRenderer.getMainCamera().getPosition()
                    + " in a compiled section " + minecraft.levelRenderer.isSectionCompiled(
                    minecraft.gameRenderer.getMainCamera().getBlockPosition()) + ", " + minecraft.levelRenderer.getSectionStatistics());
            for (Entity each : minecraft.level.entitiesForRendering()) {
                if (each instanceof Togabito sinner) {
                    told.append("; ").append(sinner.kind()).append(" at ").append(sinner.position()).append(" alive ")
                            .append(sinner.isAlive()).append(" hidden ").append(ClientSouls.isHiddenFromViewer(sinner))
                            .append(" in a compiled section ").append(minecraft.levelRenderer.isSectionCompiled(sinner.blockPosition()));
                }
            }
            BleachMod.LOGGER.warn("Smoke test: sinners of Hell not drawn after {} ticks more: {}", sinnerWaitTicks, told);
            minecraft.levelRenderer.needsUpdate();
        }
        return true;
    }

    private static boolean inHell(Minecraft minecraft, LocalPlayer player) {
        return minecraft.level.dimension() == BleachWorlds.HELL && minecraft.level.effects() instanceof HellEffects
                && player.onGround();
    }

    private static boolean inShadow(Minecraft minecraft, LocalPlayer player) {
        return minecraft.level.dimension() == BleachWorlds.SCHATTEN_BEREICH
                && minecraft.level.effects() instanceof SchattenEffects && player.onGround();
    }

    private static boolean inPalace(Minecraft minecraft, LocalPlayer player) {
        return minecraft.level.dimension() == BleachWorlds.REIOKYU
                && minecraft.level.effects() instanceof ReiokyuEffects && player.onGround();
    }

    private static boolean inWahrwelt(Minecraft minecraft, LocalPlayer player) {
        return minecraft.level.dimension() == BleachWorlds.WAHRWELT
                && minecraft.level.effects() instanceof WahrweltEffects && player.onGround();
    }

    /** Whether a Gate of Hell with no body stands wide open before the soul, unhidden. */
    private static boolean gateStandsOpen(Minecraft minecraft) {
        return nearest(minecraft, HellGate.class, SUMMONED_RANGE, gate -> !ClientSouls.isHiddenFromViewer(gate)
                && gate.body() == null && gate.openness(0.0F) == 1.0F) != null;
    }

    /** Whether a mask's window is about to run out with the mask not yet drawn. */
    private static boolean maskLate() {
        int since = ticksInWorld - MASKS_AT - 7;
        if (ticksInWorld >= HALF_MASK_AT) {
            return ticksInWorld == HALF_MASK_AT + 15 && !windowsPassed.contains(HALF_MASK_AT + 2);
        }
        return since >= 0 && since % 6 == 3 && !windowsPassed.contains(ticksInWorld - 3);
    }

    /** Whether the soul stands beyond the villager it looked at, turned about to face it. */
    private static boolean steppedBehind(Minecraft minecraft, LocalPlayer player) {
        Villager foe = nearest(minecraft, Villager.class, 3.0, Entity::isAlive);
        return foe != null && player.getZ() < foe.getZ() - 0.6 && dashFrom.z > foe.getZ()
                && player.getLookAngle().z > 0.8;
    }

    private static boolean imageLeft(Minecraft minecraft, LocalPlayer player) {
        UtsusemiImage image = nearest(minecraft, UtsusemiImage.class, 16.0, each -> each.owner() == player);
        return image != null && UtsusemiImageRenderer.lastDrawn() == image.getId()
                && image.position().distanceTo(dashFrom) < 0.1 && image.distanceTo(player) > 3.0F;
    }

    private static boolean inCompleteFullbring(Minecraft minecraft, LocalPlayer player) {
        return FullbringLogic.completeLook(player).equals(Optional.of(FullbringKind.WEAPON))
                && CompleteFullbringLayer.drawnFrames() > suitsDrawn
                && minecraft.getResourceManager().getResource(CompleteFullbringLayer.BONE).isPresent()
                && minecraft.getResourceManager().getResource(CompleteFullbringLayer.LIGHT).isPresent();
    }

    /** Whether the sword in hand is sealed, with no armour drawn since this was last asked. */
    private static boolean outOfFullbring(LocalPlayer player) {
        int drawn = CompleteFullbringLayer.drawnFrames();
        boolean bare = drawn == suitsDrawn;
        suitsDrawn = drawn;
        return bare && player.getMainHandItem().is(Items.IRON_SWORD) && FullbringLogic.completeLook(player).isEmpty();
    }

    /** Makes the soul a Complete Fullbringer on the server, with reiryoku to spare and the sword it cherishes in hand. */
    private static void cherishSword(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        UUID self = minecraft.player.getUUID();
        if (server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(self);
                if (player != null) {
                    SoulData soul = SoulLogic.get(player);
                    UUID bond = UUID.randomUUID();
                    soul.setFullbring(soul.fullbring().withBorn(true).withCherished(bond));
                    soul.setTier(PowerPath.FULLBRING, FullbringLogic.COMPLETE);
                    soul.setReiryoku((float) soul.maxReiryoku());
                    ItemStack sword = new ItemStack(Items.IRON_SWORD);
                    sword.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(self, bond, FullbringLogic.bondMinutes()));
                    player.setItemSlot(EquipmentSlot.MAINHAND, sword);
                }
            });
        }
    }

    private static boolean bodyLies(Minecraft minecraft, LocalPlayer player) {
        LeftBody body = nearest(minecraft, LeftBody.class, 4.0, Entity::isAlive);
        return body != null && LeftBodyRenderer.lastDrawn() == body.getId()
                && ClientSouls.appearance(player).bodyLook() == (BodyRecord.LOOK_OUT | BodyRecord.LOOK_GARB)
                && ShihakushoLayer.drawnFrames() > garbDrawn
                && minecraft.getResourceManager().getResource(ShihakushoLayer.OUTER).isPresent();
    }

    private static boolean backInBody(Minecraft minecraft, LocalPlayer player) {
        return spiritGone(minecraft, LeftBody.class) && ClientSouls.appearance(player).bodyLook() == 0;
    }

    /** Whether the client last drew the Captain-Commander, and a haori since he was summoned, in textures the game has. */
    private static boolean commanderDrawn(Minecraft minecraft) {
        return GoteiLayer.haoriFrames() > haoriDrawn
                && officerDrawn(minecraft, each -> each.person() == DivisionOfficer.Person.YAMAMOTO)
                && Stream.of(GoteiLook.haori(Division.FIRST), BeardLayer.TEXTURE)
                .allMatch(texture -> minecraft.getResourceManager().getResource(texture).isPresent());
    }

    /** Whether the client has the Sixth's officer near, and last drew him, in a skin the game has. */
    private static boolean officerDrawn(Minecraft minecraft) {
        return officerDrawn(minecraft, each -> each.division() == Division.SIXTH);
    }

    private static boolean officerDrawn(Minecraft minecraft, Predicate<DivisionOfficer> which) {
        DivisionOfficer officer = nearest(minecraft, DivisionOfficer.class, 6.0, which);
        return officer != null && ShinigamiNpcRenderer.lastDrawn == officer.getId() && minecraft.getResourceManager()
                .getResource(minecraft.getEntityRenderDispatcher().getRenderer(officer).getTextureLocation(officer))
                .isPresent();
    }

    /** Whether the open dialogue, an officer's or the commander's, greets the soul, which left its division, as of none. */
    private static boolean greets(Minecraft minecraft, String who) {
        return minecraft.screen instanceof NpcDialogueScreen talk && talk.said.getString()
                .equals(Component.translatable("screen.bleach.dialogue." + who + ".shinigami").getString());
    }

    /** The soul screen's row about the soul's place in the Gotei 13, as its client reads it, or empty for none. */
    private static String place(LocalPlayer player) {
        Component line = Gotei.screenLine(player.getData(SoulAttachments.SOUL));
        return line == null ? "" : line.getString();
    }

    /** Whether the soul is at half its pace by its own white-out, as its client sees it. */
    private static boolean thaws(LocalPlayer player) {
        return player.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(BankaiForms.THAW_ID) != null;
    }

    /** What a soul with a named zanpakutō is given before its spirit stands out. */
    private static final List<String> STANDS_OUT = List.of("bleach zanpakuto @s bankai grant", "bleach reiryoku @s 800 800",
            "effect give @s minecraft:resistance 30 4 true");

    /** The soul, bound to this spirit with its Bankai granted, has it drawn out before it and looks north at this pitch. */
    private static void standOut(Minecraft minecraft, String spirit, int pitch) {
        for (String each : List.of("item replace entity @s weapon.mainhand with bleach:asauchi",
                "bleach zanpakuto @s spirit bleach:" + spirit, "bleach zanpakuto @s bond 1000", "bleach zanpakuto @s name")) {
            command(minecraft, each);
        }
        STANDS_OUT.forEach(each -> command(minecraft, each));
        command(minecraft, "tp @s ~ ~ ~ 180 " + pitch);
        command(minecraft, "bleach zanpakuto @s bankai spirit");
    }

    private static void letGo(Minecraft minecraft) {
        command(minecraft, "bleach zanpakuto @s bankai revoke");
        command(minecraft, "bleach zanpakuto @s reset");
        command(minecraft, "effect clear @s minecraft:resistance");
    }

    private static boolean dragonOut(Minecraft minecraft) {
        return nearest(minecraft, DragonSpirit.class, 16.0, spirit -> true) != null
                && DragonSpiritRenderer.drawn > spiritsDrawn;
    }

    /** Whether the soul holds Daiguren Hyōrinmaru, its wings drawn, which only the camera behind it lets them be. */
    private static boolean inDaiguren(LocalPlayer player) {
        return BankaiLook.worn(player) == BankaiLook.DAIGUREN_HYORINMARU && IceWingsLayer.drawn > 0;
    }

    /** Asks for a release, the soul's blade settled at once: on the server it is as old as if its time had gone by. */
    private static void release(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers()
                .forEach(each -> each.tickCount += ShikaiEvents.SETTLE_TICKS));
        BleachNetwork.requestZanpakutoKey(ZanpakutoKey.RELEASE);
    }

    /** Whether the spirit of this sealed sword stands near, drawn since it came out, in a texture the client has. */
    private static boolean personOut(Minecraft minecraft, int sealed) {
        PersonSpirit person = nearest(minecraft, PersonSpirit.class, 16.0, spirit -> true);
        return person != null && PersonSpiritRenderer.drawnFrames() > spiritsDrawn
                && modelOf(person.getMainHandItem()) == sealed && person.shown().map(PersonSpiritRenderer::skin)
                        .filter(skin -> minecraft.getResourceManager().getResource(skin).isPresent()).isPresent();
    }

    /** Whether the soul holds Hakka no Togame, its robe drawn since her beat began, which only the camera lets it be. */
    private static boolean inHakka(Minecraft minecraft, LocalPlayer player) {
        return BankaiLook.worn(player) == BankaiLook.HAKKA_NO_TOGAME && BankaiCoatLayer.drawnFrames() > coatsDrawn
                && minecraft.getResourceManager().getResource(BankaiCoatLayer.HAKKA_NO_TOGAME_ROBE).isPresent()
                && minecraft.getItemRenderer().getModel(player.getMainHandItem(), minecraft.level, player, 0)
                        .getParticleIcon().contents().name().equals(BleachMod.id("item/hakka_no_togame"));
    }

    /** Whether the soul holds his Bankai as its client sees it, the look that empties its hand, with petals in the slot. */
    private static boolean inKageyoshi(Minecraft minecraft, LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        return BankaiLook.worn(player) == BankaiLook.SENBONZAKURA_KAGEYOSHI
                && minecraft.getItemRenderer().getModel(held, minecraft.level, player, 0).getParticleIcon().contents()
                        .name().equals(BleachMod.id("item/senbonzakura_kageyoshi"));
    }

    /** Whether more is in the air than the rows of light's 144 motes and what the call itself may have left. */
    private static boolean cloudsFly(Minecraft minecraft, LocalPlayer player) {
        return inKageyoshi(minecraft, player) && Integer.parseInt(minecraft.particleEngine.countParticles()) > 300;
    }

    private static boolean rowStands(Minecraft minecraft) {
        Set<ResourceLocation> drawn = new HashSet<>(Set.of(MissingTextureAtlasSprite.getLocation()));
        return minecraft.level.getEntitiesOfClass(ArmorStand.class, minecraft.player.getBoundingBox().inflate(32.0),
                stand -> drawn.add(minecraft.getItemRenderer().getModel(stand.getMainHandItem(), minecraft.level, stand, 0)
                        .getParticleIcon().contents().name())).size() == LAST_BLADE - SENBONZAKURA + 1
                && drawn.contains(BleachMod.id("item/senbonzakura"));
    }

    private static boolean petalsFly(Minecraft minecraft, LocalPlayer player) {
        return modelOf(player.getMainHandItem()) == SENBONZAKURA + 1
                && Integer.parseInt(minecraft.particleEngine.countParticles()) > 120;
    }

    /** The checks of the trial's beat: its blades stand about the soul on the client, drawn, and are gone once it ends. */
    private static void checkBlades(Minecraft minecraft) {
        if (expectWithin(minecraft, BLADES_AT + 2, BLADES_AT + 50, () -> bladesStand(minecraft),
                "the Bankai trial's blades never stood about the soul on the client, drawn")) {
            shot(minecraft, "trial_blades");
        }
        expectWithin(minecraft, BLADES_AT + 61, BLADES_AT + 100, () -> count(minecraft, TrialBlade.class, 32.0) == 0,
                "the trial's blades still stood on the client after it had ended");
    }

    private static boolean bladesStand(Minecraft minecraft) {
        return count(minecraft, TrialBlade.class, 32.0) >= LEAST_BLADES && TrialBladeRenderer.drawnFrames() > bladesDrawn;
    }

    /** The checks of the Tenshintai's beat: the doll stands before the soul on the client, drawn, and goes once let go. */
    private static void checkDoll(Minecraft minecraft) {
        if (expectWithin(minecraft, TENSHINTAI_AT + 3, TENSHINTAI_AT + 50, () -> dollStands(minecraft),
                "the Tenshintai set down never stood before the soul on the client, drawn")) {
            shot(minecraft, "tenshintai");
        }
        expectWithin(minecraft, TENSHINTAI_AT + 61, TENSHINTAI_AT + 100,
                () -> count(minecraft, Tenshintai.class, 32.0) == 0,
                "the Tenshintai still stood on the client after its soul's record let it go");
    }

    private static boolean dollStands(Minecraft minecraft) {
        return count(minecraft, Tenshintai.class, 8.0) == 1 && TenshintaiRenderer.drawnFrames() > dollsDrawn;
    }

    /**
     * The checks of the Vasto Lorde's beat: summoned, the three reach the client unhidden, each in the look its summon
     * named, which only the server's sending gives the client; the middle one, the nearest, is looked at for their shot.
     * Killed by command, they are gone.
     */
    private static void checkVastoLorde(Minecraft minecraft) {
        if (expectWithin(minecraft, VASTO_LORDE_AT + 2, VASTO_LORDE_AT + 35, () -> vastoLordeSeen(minecraft),
                "the three summoned Vasto Lorde never reached the client unhidden, one in each look")) {
            VastoLorde vasto = nearest(minecraft, VastoLorde.class, SUMMONED_RANGE, VastoLorde::isAlive);
            if (vasto != null) {
                // Its middle, so the whole of it, mask and all, is in the shot.
                look(minecraft, vasto.position().add(0.0, vasto.getBbHeight() * 0.5, 0.0));
            }
        }
        expectWithin(minecraft, VASTO_LORDE_AT + 44, VASTO_LORDE_AT + 100,
                () -> nearest(minecraft, VastoLorde.class, SUMMONED_RANGE, VastoLorde::isAlive) == null,
                "a Vasto Lorde killed by command still lives");
    }

    private static boolean vastoLordeSeen(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        Set<Integer> looks = minecraft.level.getEntitiesOfClass(VastoLorde.class,
                        player.getBoundingBox().inflate(SUMMONED_RANGE),
                        vasto -> vasto.isAlive() && !ClientSouls.isHiddenFromViewer(vasto))
                .stream().map(VastoLorde::look).collect(Collectors.toSet());
        return looks.equals(Set.of(VastoLorde.PLATED, VastoLorde.HORNED, VastoLorde.CRESTED));
    }

    /**
     * Runuganga's beat: he reaches the client unhidden with both parts and his mask in his head, and is looked at; then
     * the bottle burst on his head reaches the client as his soak.
     */
    private static void checkRunuganga(Minecraft minecraft) {
        if (expectWithin(minecraft, RUNUGANGA_AT + 2, RUNUGANGA_AT + 35, () -> runugangaSeen(minecraft),
                "the summoned Runuganga never reached the client unhidden, or his parts were not on his body")) {
            Runuganga giant = nearest(minecraft, Runuganga.class, SUMMONED_RANGE, Runuganga::isAlive);
            if (giant != null) {
                look(minecraft, giant.position().add(0.0, giant.getBbHeight() * 0.5, 0.0));
            }
        }
        expectWithin(minecraft, RUNUGANGA_AT + 44, RUNUGANGA_AT + 70, () -> runugangaSoaked(minecraft),
                "a bottle of water burst on Runuganga's head, but the client never had him soaked");
    }

    private static boolean runugangaSoaked(Minecraft minecraft) {
        Runuganga giant = nearest(minecraft, Runuganga.class, SUMMONED_RANGE, Runuganga::isAlive);
        return giant != null && giant.soaked();
    }

    private static boolean runugangaSeen(Minecraft minecraft) {
        Runuganga giant = nearest(minecraft, Runuganga.class, SUMMONED_RANGE,
                body -> body.isAlive() && !ClientSouls.isHiddenFromViewer(body));
        return giant != null && minecraft.level.getPartEntities().containsAll(Arrays.asList(giant.getParts()))
                && giant.head().getBoundingBox().inflate(0.01).contains(HollowMask.maskCenter(giant));
    }

    /**
     * A table beat's checks: each body is seen sealed ({@link #bodiesSeen}); the soul looks at the beat's point, and each
     * is put in its form, and its act done to it, on the server, as no command can. Then each client copy has its form
     * and that form's box, and is drawn in it with the parts it should show. Killed by command, they are gone.
     */
    private static void checkWindow(Minecraft minecraft, Window window) {
        int at = window.at();
        if (expectWithin(minecraft, at + 2, at + 35, () -> bodiesSeen(minecraft, window) != null, "the " + window.name()
                + " beat's named Espada never reached the client unhidden and sealed, or were not drawn sealed")) {
            seenAs = bodiesSeen(minecraft, window);
            if (window == LINE_UP) {
                grimmjowFacing = seenAs[window.sitters().indexOf(GRIMMJOW_FACING)];
            }
            look(minecraft, windowFrom.add(window.look()));
            for (int i = 0; i < seenAs.length; i++) {
                Sitter sitter = window.sitters().get(i);
                onServer(minecraft, seenAs[i], NamedEspada.class, body -> {
                    for (int step = 0; step < sitter.form(); step++) {
                        body.release(0);
                    }
                    sitter.act().accept(body);
                    if (body.form() == sitter.form()) {
                        formsOnServer++;
                    }
                });
            }
        }
        expectWithin(minecraft, at + 3, at + 39, () -> formsReached(minecraft, window), formsOnServer == seenAs.length
                ? "a body of the " + window.name() + " beat is not in its form and that form's box on the client, or Ira's"
                        + " fist is not at its ring: " + boxes(minecraft)
                : "only " + formsOnServer + " of the " + window.name()
                        + " beat's bodies were put in their forms on the server");
        expectWithin(minecraft, at + 4, at + 39, () -> drawnInForms(window), "a body of the " + window.name()
                + " beat was not drawn in its form, with its parts shown and its blade as it should be: " + asDrawn());
        expectWithin(minecraft, at + 64, at + 100, () -> windowGone(minecraft, window),
                "a named Espada of the " + window.name() + " beat killed by command still lives");
    }

    /** Dressed as every named Espada is, in the jacket and hakama, with an Arrancar's blade in this model in his hand. */
    private static boolean dressed(NamedEspada body, int blade) {
        return body.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARRANCAR_JACKET.get())
                && body.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ARRANCAR_HAKAMA.get())
                && body.getMainHandItem().is(ModItems.ARRANCAR_BLADE.get()) && modelOf(body.getMainHandItem()) == blade;
    }

    /**
     * The id of each of this beat's bodies, by its place among them, when each has his near the soul and no other such
     * body is there: alive, unhidden, sealed in his look and drawn so in his look's own layer, no more of him shown yet
     * and his hand drawn as his row first has it; the nearest of his type to where he was summoned, within half a block of
     * it across the ground and in height, facing within a right angle of how he was; or null.
     */
    @Nullable
    private static int[] bodiesSeen(Minecraft minecraft, Window window) {
        List<Sitter> sitters = window.sitters();
        List<NamedEspada> seen = minecraft.level.getEntitiesOfClass(NamedEspada.class,
                minecraft.player.getBoundingBox().inflate(SUMMONED_RANGE), body -> body.isAlive()
                        && !ClientSouls.isHiddenFromViewer(body) && !body.isReleased()
                        && NamedEspadaRenderer.drawnIn(body.getId()) == NamedEspada.SEALED
                        && NamedEspadaRenderer.shownIn(body.getId()) == 0
                        && sitters.stream().anyMatch(sitter -> sitter.type().get() == body.getType()
                        && NamedEspadaRenderer.heldIn(body.getId()) == sitter.first() && sitter.look().test(body)));
        if (seen.size() != sitters.size()) {
            return null;
        }
        int[] ids = new int[sitters.size()];
        Set<NamedEspada> taken = new HashSet<>();
        for (int i = 0; i < ids.length; i++) {
            Sitter sitter = sitters.get(i);
            Vec3 spot = windowFrom.add(sitter.x(), 0.0, sitter.z());
            NamedEspada his = null;
            for (NamedEspada body : seen) {
                if (body.getType() == sitter.type().get() && !taken.contains(body) && (his == null
                        || horizontalDistance(body.position(), spot) < horizontalDistance(his.position(), spot))) {
                    his = body;
                }
            }
            if (his == null || horizontalDistance(his.position(), spot) >= 0.5 || Math.abs(his.getY() - spot.y) >= 0.5
                    || Math.abs(Mth.wrapDegrees(his.getYRot() - sitter.yaw())) >= 90.0F) {
                return null;
            }
            taken.add(his);
            ids[i] = his.getId();
        }
        return ids;
    }

    /**
     * Whether each client copy of this beat's bodies has its synced form, each put in its form so and the rest sealed, and
     * the box of that form: a client works that out for itself as the form comes, which no game test sees.
     */
    private static boolean formsReached(Minecraft minecraft, Window window) {
        return IntStream.range(0, seenAs.length).allMatch(i -> {
            Sitter sitter = window.sitters().get(i);
            return minecraft.level.getEntity(seenAs[i]) instanceof NamedEspada body && body.form() == sitter.form()
                    && body.getBbWidth() == sitter.size().width() && body.getBbHeight() == sitter.size().height()
                    && fistPlaced(minecraft, body);
        });
    }

    /** Whether Ira's fist, stuck in the floor, is a box of the client's world in the middle of the ring he synced it. */
    private static boolean fistPlaced(Minecraft minecraft, NamedEspada body) {
        return !(body instanceof Yammy his) || !his.great() || his.act() == Yammy.NOTHING || his.ring() != null
                && minecraft.level.getPartEntities().containsAll(Arrays.asList(his.getParts()))
                && his.getParts()[0].getBbWidth() > 1.0F && his.getParts()[0].position().distanceTo(his.ring()) < 0.01;
    }

    /** Each body's form and box on the client, in its row's order: for a failure. */
    private static String boxes(Minecraft minecraft) {
        return Arrays.stream(seenAs).mapToObj(id -> minecraft.level.getEntity(id) instanceof NamedEspada body ? body.form()
                + ", " + body.getBbWidth() + " by " + body.getBbHeight() : "gone").collect(Collectors.joining("; "));
    }

    /** Whether each was last drawn in its form, that form's or head's parts and its blade shown as they should be. */
    private static boolean drawnInForms(Window window) {
        return IntStream.range(0, seenAs.length).allMatch(i -> {
            Sitter sitter = window.sitters().get(i);
            return NamedEspadaRenderer.drawnIn(seenAs[i]) == sitter.form()
                    && NamedEspadaRenderer.shownIn(seenAs[i]) == sitter.shown()
                    && NamedEspadaRenderer.heldIn(seenAs[i]) == sitter.held();
        });
    }

    /** Each body's form, how many parts it showed and its blade's form, as last drawn, in its row's order: for a failure. */
    private static String asDrawn() {
        return Arrays.stream(seenAs).mapToObj(id -> NamedEspadaRenderer.drawnIn(id) + "/" + NamedEspadaRenderer.shownIn(id)
                + "/" + NamedEspadaRenderer.heldIn(id)).collect(Collectors.joining(", "));
    }

    /** Whether no body of this beat's types lives near the soul. */
    private static boolean windowGone(Minecraft minecraft, Window window) {
        return nearest(minecraft, Entity.class, SUMMONED_RANGE, entity -> entity.isAlive()
                && window.sitters().stream().anyMatch(sitter -> sitter.type().get() == entity.getType())) == null;
    }

    /** Whether this beat stands before the last tick of one of its checks, not passed yet, that would not pass now. */
    private static boolean windowWaits(Minecraft minecraft, Window window) {
        int at = window.at(), tick = ticksInWorld - at;
        return tick == 34 && !windowsPassed.contains(at + 2) && bodiesSeen(minecraft, window) == null
                || tick == 38 && !windowsPassed.containsAll(List.of(at + 3, at + 4))
                && !(formsReached(minecraft, window) && drawnInForms(window))
                || tick == 99 && !windowsPassed.contains(at + 64) && !windowGone(minecraft, window);
    }

    /**
     * Grimmjow's arts: told on the server to loose his Garra de la Pantera, a dart is drawn and his look shows his
     * release but his two blades; his hands raised, his arms are drawn so; his rake shows ten claws, his arms lowered.
     */
    private static void checkGrimmjowArts(Minecraft minecraft) {
        expectWithin(minecraft, LINE_UP_AT + 43, LINE_UP_AT + 58, ClientSmokeTest::grimmjowLoosed,
                "no dart of his Garra de la Pantera was drawn, or his look still showed his forearm blades");
        expectWithin(minecraft, LINE_UP_AT + 45, LINE_UP_AT + 52, () -> NamedEspadaRenderer.raisedIn(grimmjowFacing),
                "the Grimmjow raising his hands for a Desgarrón was not drawn with his arms raised");
        expectWithin(minecraft, LINE_UP_AT + 54, LINE_UP_AT + 59, () -> grimmjowRaked(minecraft),
                "his Desgarrón's ten claws were not seen, or his arms were still drawn raised after it");
    }

    /** Whether his ten claws, fired beams of his blue, are seen near the soul, and he was last drawn with arms down. */
    private static boolean grimmjowRaked(Minecraft minecraft) {
        return !NamedEspadaRenderer.raisedIn(grimmjowFacing) && minecraft.level.getEntitiesOfClass(CeroBeam.class,
                minecraft.player.getBoundingBox().inflate(SUMMONED_RANGE),
                beam -> beam.isFired() && beam.colour() == Grimmjow.ROW.look().bladeColour()).size()
                >= 2 * Grimmjow.CLAWS_PER_HAND;
    }

    /** Whether a dart was drawn since he was made to loose, and his look last showed 9 parts, his blades gone. */
    private static boolean grimmjowLoosed() {
        return DartRenderer.drawnFrames() > grimmjowDartsBefore && NamedEspadaRenderer.shownIn(grimmjowFacing) == 9;
    }

    /** Sets Szayelaporro's engine, with a reach in blocks, and his two in his beat's air, and stills them once joined. */
    private static void furnish(NamedEspada body) {
        ServerLevel level = (ServerLevel) body.level();
        Vec3 at = body.position();
        ((Szayelaporro) body).furnish(level, at.add(-2.5, 0.0, -1.5), 6.0, at.add(-1.5, 0.0, 1.0), at.add(1.5, 0.0, 1.0));
        level.getEntitiesOfClass(EspadaCreature.class, body.getBoundingBox().inflate(4.0), each -> each.owner() == body)
                .forEach(each -> each.setNoAi(true));
    }

    /** Szayelaporro's engine, Lumina and Verona: each is seen near him and drawn, and each is gone as he is killed. */
    private static void checkFurnishings(Minecraft minecraft) {
        expectWithin(minecraft, LABORATORY_AT + 5, LABORATORY_AT + 39, () -> furnishings(minecraft, true).size() == 3,
                "of Szayelaporro's engine, Lumina and Verona the client saw and drew only " + furnishings(minecraft, true));
        expectWithin(minecraft, LABORATORY_AT + 65, LABORATORY_AT + 100, () -> furnishings(minecraft, false).isEmpty(),
                "Szayelaporro was killed and left " + furnishings(minecraft, false));
    }

    /**
     * The names of these near the soul, or only of those seen: unhidden, drawn, the two in skins the client has, and
     * stilled, which comes as a form does, in its tick's changes, so after the fill's blocks.
     */
    private static Set<String> furnishings(Minecraft minecraft, boolean seen) {
        return minecraft.level.getEntitiesOfClass(EspadaCreature.class, minecraft.player.getBoundingBox()
                .inflate(SUMMONED_RANGE), each -> !seen || each.isNoAi() && !ClientSouls.isHiddenFromViewer(each)
                && (each instanceof EspadaServant his ? EspadaServantRenderer.lastDrawn(his.isVerona()) == his.getId()
                && minecraft.getResourceManager().getResource(minecraft.getEntityRenderDispatcher().getRenderer(his)
                .getTextureLocation(his)).isPresent()
                : SealEngineRenderer.lastDrawn() == each.getId()))
                .stream().map(each -> each.getName().getString()).collect(Collectors.toSet());
    }

    /** Sets a copy of the smoke's own soul in his beat's air, before his wings and clear of every body, and stills it. */
    private static void copySoul(NamedEspada body) {
        Szayelaporro his = (Szayelaporro) body;
        ServerPlayer soul = ((ServerLevel) body.level()).players().getFirst();
        SoulCopy.of(his, soul, body.position().add(-1.8, 0.0, 1.5)).setNoAi(true);
        // And a doll of it at his other side, the wing it came of drawn back: still, it keeps its gems and asks for no soul.
        TitereDoll.of(his, soul, body.position().add(1.4, 0.8, 0.8)).setNoAi(true);
        his.setWinds(Szayelaporro.TITERE);
    }

    /** The copy of the soul, and the doll of it: each seen beside him and drawn, and gone as he is killed. */
    private static void checkCopy(Minecraft minecraft) {
        expectWithin(minecraft, LABORATORY_AT + 6, LABORATORY_AT + 39, () -> copyOf(minecraft, true) != null,
                "no copy of the soul reached the client unhidden, stilled and with the soul's id, or it was not drawn in the"
                        + " soul's own skin with a copy's eyes over it");
        expectWithin(minecraft, LABORATORY_AT + 66, LABORATORY_AT + 100, () -> copyOf(minecraft, false) == null,
                "Szayelaporro was killed and left a copy of the soul");
        expectWithin(minecraft, LABORATORY_AT + 7, LABORATORY_AT + 39, () -> titereOf(minecraft, true) != null,
                "no doll of the soul reached the client unhidden, stilled, whole and the soul's own, or it was not drawn");
        expectWithin(minecraft, LABORATORY_AT + 67, LABORATORY_AT + 100, () -> titereOf(minecraft, false) == null,
                "Szayelaporro was killed and left a doll of the soul");
    }

    /**
     * The copy near the soul, or only one seen: unhidden, stilled as a furnishing is, of the soul by its id, and its eyes
     * drawn over the skin the soul's own body has, in a texture the client has; or null.
     */
    @Nullable
    private static SoulCopy copyOf(Minecraft minecraft, boolean seen) {
        return nearest(minecraft, SoulCopy.class, SUMMONED_RANGE, copy -> !seen || copy.isNoAi()
                && !ClientSouls.isHiddenFromViewer(copy) && copy.soulId().equals(Optional.of(minecraft.player.getUUID()))
                && SoulCopyRenderer.lastDrawn() == copy.getId() && minecraft.getEntityRenderDispatcher().getRenderer(copy)
                .getTextureLocation(copy).equals(minecraft.player.getSkin().texture())
                && minecraft.getResourceManager().getResource(SoulCopyRenderer.EYES).isPresent());
    }

    /** The doll near the soul, or only one seen: unhidden, stilled, of the soul, its gems whole, and drawn; or null. */
    @Nullable
    private static TitereDoll titereOf(Minecraft minecraft, boolean seen) {
        return nearest(minecraft, TitereDoll.class, SUMMONED_RANGE, doll -> !seen || doll.isNoAi()
                && !ClientSouls.isHiddenFromViewer(doll) && doll.soul() == minecraft.player
                && doll.gemsLeft() == TitereDoll.GEMS.size() && TitereDollRenderer.lastDrawn == doll.getId());
    }

    /** Whether Lilynette is on the client, unhidden and ducking, and has been drawn so: she is nowhere else in the run. */
    private static boolean lilynetteDucks(Minecraft minecraft) {
        return LilynetteRenderer.ducksDrawn > 0 && nearest(minecraft, Lilynette.class, SUMMONED_RANGE,
                her -> her.state() == Lilynette.DUCKS && !ClientSouls.isHiddenFromViewer(her)) != null;
    }

    /** Whether the beat's Ulquiorra released twice was last drawn short of the 11 parts he shows there but for his spear. */
    private static boolean ulquiorraFades() {
        int shown = NamedEspadaRenderer.shownIn(seenAs[2]);
        return shown >= 0 && shown < 11;
    }

    /** Whether the beat's one Harribel is lit on the client, and her blade in the model that is drawn so. */
    private static boolean hollowLit(Minecraft minecraft) {
        return minecraft.level.getEntity(seenAs[0]) instanceof Harribel her && her.act() == Harribel.LIT
                && minecraft.getItemRenderer().getModel(her.getMainHandItem(), minecraft.level, her, 0).getParticleIcon()
                        .contents().name().equals(BleachMod.id("item/tiburon_lit"));
    }

    private static boolean waterLies(Minecraft minecraft) {
        return nearest(minecraft, TiburonWater.class, SUMMONED_RANGE, water -> !ClientSouls.isHiddenFromViewer(water)
                && TiburonWaterRenderer.lastDrawn == water.getId()) != null;
    }

    /** Zommari's image: seen beside him and drawn, and gone as he is killed. */
    private static void checkImage(Minecraft minecraft) {
        expectWithin(minecraft, ZOMMARI_AT + 5, ZOMMARI_AT + 39, () -> imageOf(minecraft, true) != null,
                "the image Zommari left never reached the client unhidden, or was not drawn");
        expectWithin(minecraft, ZOMMARI_AT + 65, ZOMMARI_AT + 100, () -> imageOf(minecraft, false) == null,
                "Zommari was killed and left his image");
    }

    /** The image near the soul, or only one seen, unhidden and drawn; or null. */
    @Nullable
    private static SonidoImage imageOf(Minecraft minecraft, boolean seen) {
        return nearest(minecraft, SonidoImage.class, SUMMONED_RANGE, image -> !seen
                || !ClientSouls.isHiddenFromViewer(image) && SonidoImageRenderer.lastDrawn() == image.getId());
    }

    /** Winds the first Nnoitra up to his great sweep, and brings Tesla, no sitter of the row's, to his left, stilled. */
    private static void attend(NamedEspada body) {
        ((Nnoitra) body).setWinds(Nnoitra.SWEEP);
        Tesla tesla = ((Nnoitra) body).bring((ServerLevel) body.level(), body.position().add(2.0, 0.0, 0.5));
        tesla.setNoAi(true);
        tesla.guard(true);
    }

    /** Throws the second one's blade east, and brings his own Tesla, no sitter either, before him, stilled and released. */
    private static void hurl(NamedEspada body) {
        ThrownCrescent.launch((Nnoitra) body, new Vec3(1.0, 0.0, 0.0));
        Tesla tesla = ((Nnoitra) body).bring((ServerLevel) body.level(), body.position().add(0.2, 0.0, 3.3));
        tesla.setNoAi(true);
        tesla.release();
    }

    /** Nnoitra's blade: seen out on its chain and drawn there, and gone as he is killed. So with Tesla at his side. */
    private static void checkCrescent(Minecraft minecraft) {
        expectWithin(minecraft, NNOITRA_AT + 6, NNOITRA_AT + 39, () -> crescentOut(minecraft, true),
                "the blade Nnoitra threw never reached the client unhidden, or was not drawn");
        expectWithin(minecraft, NNOITRA_AT + 65, NNOITRA_AT + 100, () -> !crescentOut(minecraft, false),
                "Nnoitra was killed and left his blade");
        expectWithin(minecraft, NNOITRA_AT + 7, NNOITRA_AT + 39, () -> teslaBeside(minecraft, true),
                "Tesla never reached the client unhidden and still, or his look was not drawn");
        expectWithin(minecraft, NNOITRA_AT + 9, NNOITRA_AT + 39, () -> bruteBeside(minecraft),
                "Tesla released never reached the client unhidden and at his size, or his look was not drawn");
        expectWithin(minecraft, NNOITRA_AT + 66, NNOITRA_AT + 100, () -> !teslaBeside(minecraft, false),
                "Nnoitra was killed and left Tesla");
    }

    /** Whether Tesla is near the soul: asked if he is seen, unhidden, stilled and drawn. */
    private static boolean teslaBeside(Minecraft minecraft, boolean seen) {
        return nearest(minecraft, Tesla.class, SUMMONED_RANGE, his -> !seen || his.isNoAi()
                && !ClientSouls.isHiddenFromViewer(his) && TeslaRenderer.lastDrawn == his.getId()
                && TeslaRenderer.shieldDrawn) != null;
    }

    /** Whether a Tesla released is, at the brute's height, unhidden, stilled and drawn. */
    private static boolean bruteBeside(Minecraft minecraft) {
        return nearest(minecraft, Tesla.class, SUMMONED_RANGE, his -> his.released() && his.getBbHeight() > 2.9F
                && his.isNoAi() && !ClientSouls.isHiddenFromViewer(his) && TeslaRenderer.bruteDrawn == his.getId()) != null;
    }

    /** Whether a thrown blade is near the soul: asked if it is seen, one unhidden and drawn. */
    private static boolean crescentOut(Minecraft minecraft, boolean seen) {
        return nearest(minecraft, ThrownCrescent.class, SUMMONED_RANGE, blade -> !seen
                || !ClientSouls.isHiddenFromViewer(blade) && ThrownCrescentRenderer.lastDrawn == blade.getId()) != null;
    }

    /** Holds the dark of Aaroniero's hall to its numbers as the steps begin, for no beat goes to look at it. */
    private static void checkDark(Minecraft minecraft) {
        expect(minecraft, HuecoMundoEffects.kept(0, 1.0F) == 0.25F && HuecoMundoEffects.kept(4, 1.0F) == 0.5F
                        && HuecoMundoEffects.kept(12, 1.0F) == 1.0F && HuecoMundoEffects.kept(0, 0.0F) == 1.0F,
                "Aaroniero's dark no longer keeps a quarter of the dome's light where no block lights a cell, half where"
                        + " the light is 4 and all from 12 up, or that light fades with no dark there");
    }

    /**
     * Holds each table row to its rules as the steps begin, and all of them to their times; and rows made to break those
     * rules, three ways and two, to what each breaks.
     */
    private static void checkTable(Minecraft minecraft) {
        for (Window window : WINDOWS) {
            List<String> problems = tableProblems(window);
            expect(minecraft, problems.isEmpty(), String.join("; ", problems));
        }
        List<String> late = timeProblems(WINDOWS);
        expect(minecraft, late.isEmpty(), String.join("; ", late));
        // Grimmjow's two, 2 apart, held to a spacing of 3 in a fill too big for /fill that leaves the second outside.
        Window probe = new Window("probe", RUN_ENDS_AT - 1, new BoundingBox(-40, 0, -40, 0, 20, 40), 3.0,
                List.of(Vec3.ZERO), Vec3.ZERO, List.of(GRIMMJOW_FACING, GRIMMJOW_AWAY));
        List<String> caught = tableProblems(probe);
        expect(minecraft, caught.size() == 3 && caught.get(0).endsWith("/fill takes")
                        && caught.get(1).endsWith("its body 1") && caught.get(2).endsWith("its beat clears"),
                "the table's check no longer finds a fill too big, two bodies too near and one outside its air: " + caught);
        // Two beats that share a first tick, then one the run's end cuts short.
        List<String> timed = timeProblems(List.of(LINE_UP, LINE_UP, probe));
        expect(minecraft, timed.size() == 2 && timed.get(0).endsWith("the line_up beat begins")
                        && timed.get(1).endsWith("the run ends"),
                "the table's check no longer finds two beats at one tick and one past the run's end: " + timed);
    }

    /**
     * How the rows break the table's times, or none: a beat not over, {@link #WINDOW_TICKS} from its first tick, as the
     * next begins, for {@link #expectWithin} knows a check by its first tick alone and only the latest beat's bodies are
     * kept; or as the run ends, which would then pass with the beat's checks unasked.
     */
    private static List<String> timeProblems(List<Window> windows) {
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < windows.size(); i++) {
            Window next = i + 1 < windows.size() ? windows.get(i + 1) : null;
            if ((next == null ? RUN_ENDS_AT : next.at()) < windows.get(i).at() + WINDOW_TICKS) {
                problems.add("the " + windows.get(i).name() + " beat is not over as the "
                        + (next == null ? "run ends" : next.name() + " beat begins"));
            }
        }
        return problems;
    }

    /**
     * How a row breaks the table's rules, or none: a fill past the 32,768 blocks /fill takes; more bodies than the renderer
     * keeps the drawing of; a body, in its form's box, outside its air wherever in its block the soul stands; or two
     * bodies, or a body and the soul at a stand, that overlap or stand nearer across the ground than its spacing.
     */
    private static List<String> tableProblems(Window window) {
        List<String> problems = new ArrayList<>();
        BoundingBox fill = window.fill();
        String beat = "the " + window.name() + " beat";
        if (fill.getXSpan() * fill.getYSpan() * fill.getZSpan() > 32_768) {
            problems.add(beat + "'s fill passes the 32,768 blocks /fill takes");
        }
        if (window.sitters().size() > NamedEspadaRenderer.DRAWN_KEPT) {
            problems.add(beat + " has more bodies than the " + NamedEspadaRenderer.DRAWN_KEPT + " the renderer keeps");
        }
        for (int i = 0; i < window.sitters().size(); i++) {
            AABB body = box(window.sitters().get(i));
            String which = beat + "'s body " + i + ", at " + body.getCenter();
            if (body.minX < fill.minX() || body.maxX > fill.maxX() || body.minY < fill.minY() || body.maxY > fill.maxY()
                    || body.minZ < fill.minZ() || body.maxZ > fill.maxZ()) {
                problems.add(which + ", stands outside the air its beat clears");
            }
            for (Vec3 stand : window.stands()) {
                if (!apart(body, EntityType.PLAYER.getDimensions().makeBoundingBox(stand), window.spacing())) {
                    problems.add(which + ", stands too near the soul at " + stand);
                }
            }
            for (int j = i + 1; j < window.sitters().size(); j++) {
                if (!apart(body, box(window.sitters().get(j)), window.spacing())) {
                    problems.add(which + ", stands too near its body " + j);
                }
            }
        }
        return problems;
    }

    /** The box this body has in its form where it is summoned, about the soul as its beat began. */
    private static AABB box(Sitter sitter) {
        return sitter.size().makeBoundingBox(sitter.x(), 0.0, sitter.z());
    }

    /** Whether these boxes stand apart, their middles this far apart across the ground but for a millionth of a block. */
    private static boolean apart(AABB a, AABB b, double spacing) {
        return !a.intersects(b) && horizontalDistance(a.getCenter(), b.getCenter()) >= spacing - 1.0E-6;
    }

    /**
     * A table beat's steps: at 0 what the last one kept is forgotten, the soul faces north, level, its air is cleared (a
     * block set first at each far corner) and its bodies summoned still before it; at 40, past the forms window, the
     * client must see both blocks gone, for the forms were put on after the fill and a server tick sends its blocks before
     * its bodies' changes, and it is shot; at 62 they are killed near the soul alone, so that one kept at his post in Las
     * Noches, if loaded, is left be.
     */
    private static void stepWindow(Minecraft minecraft, Window window) {
        int tick = ticksInWorld - window.at();
        BoundingBox fill = window.fill();
        if (tick == 0) {
            windowFrom = minecraft.player.position();
            seenAs = window.sitters().stream().mapToInt(sitter -> -1).toArray();
            formsOnServer = 0;
            command(minecraft, "tp @s ~ ~ ~ 180 0");
            command(minecraft, String.format(Locale.ROOT, "setblock ~%d ~%d ~%d stone", fill.minX(), fill.minY(),
                    fill.minZ()));
            command(minecraft, String.format(Locale.ROOT, "setblock ~%d ~%d ~%d stone", fill.maxX(), fill.maxY(),
                    fill.maxZ()));
            command(minecraft, String.format(Locale.ROOT, "fill ~%d ~%d ~%d ~%d ~%d ~%d air", fill.minX(), fill.minY(),
                    fill.minZ(), fill.maxX(), fill.maxY(), fill.maxZ()));
            for (Sitter sitter : window.sitters()) {
                command(minecraft, "summon " + EntityType.getKey(sitter.type().get()) + " ~" + sitter.x() + " ~ ~"
                        + sitter.z() + " " + STILL.replace("[0f,", "[" + sitter.yaw() + "f,"));
            }
        } else if (tick == 40) {
            BlockPos low = BlockPos.containing(windowFrom.add(fill.minX(), fill.minY(), fill.minZ()));
            BlockPos high = BlockPos.containing(windowFrom.add(fill.maxX(), fill.maxY(), fill.maxZ()));
            expect(minecraft, minecraft.level.getBlockState(low).isAir() && minecraft.level.getBlockState(high).isAir(),
                    "the " + window.name() + " beat's fill did not clear the blocks set at its corners, " + low + " and "
                            + high);
            shot(minecraft, window.name());
        } else if (tick == 62) {
            window.sitters().stream().map(sitter -> EntityType.getKey(sitter.type().get())).distinct().forEach(type ->
                    command(minecraft, "kill @e[type=" + type + ",distance=.." + (int) SUMMONED_RANGE + "]"));
        }
    }

    /**
     * Does this to the named Espada of this class with this id on the server thread, as no command or NBT can: his
     * release, with no hold, as the blow to his share of his health would, for his form is never saved, and his arts,
     * which only his goals begin.
     */
    private static <E extends NamedEspada> void onServer(Minecraft minecraft, int id, Class<E> type, Consumer<E> act) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                Entity body = player == null ? null : player.serverLevel().getEntity(id);
                if (type.isInstance(body)) {
                    act.accept(type.cast(body));
                }
            });
        }
    }

    /**
     * Has the soul, once it is an Arrancar, win the Sexta's seat on the server thread by what Grimmjow's fall does for the
     * soul that did him most harm, its strength unasked: he is marked away, beaten by it, and it is noted, seated and kept.
     * No command gives a named Espada's seat. It stays won while he is away, for days of the server's running, so past the
     * run's end whatever its later beats do: none moves the game's time or resets him.
     */
    private static void winSextaOnServer(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                if (player == null || !ArrancarLogic.isArrancar(SoulLogic.get(player))) {
                    return;
                }
                SoulData data = SoulLogic.get(player);
                EspadaKeeper sexta = EspadaKeeper.GRIMMJOW;
                ArrancarRoster roster = ArrancarRoster.get(server);
                long now = BossLedger.now(server);
                BossLedger.get(server).markAway(sexta.id(), now, sexta.returnDays(), List.of(player.getUUID()));
                roster.note(player.getUUID(), player.getGameProfile().getName(),
                        data.hollow().arrancar().rank().numero(), data.maxReiryoku(), now);
                if (roster.win(player.getUUID(), sexta.seat(), now)) {
                    ArrancarRoster.keep(player, data, roster, now);
                }
            });
        }
    }

    /** Whether Zangetsu stands near, drawn since he came out, in a texture the client has, with his cleaver in hand. */
    private static boolean zangetsuOut(Minecraft minecraft) {
        ZangetsuSpirit zangetsu = nearest(minecraft, ZangetsuSpirit.class, 16.0, spirit -> true);
        return zangetsu != null && ZangetsuSpiritRenderer.drawnFrames() > spiritsDrawn
                && modelOf(zangetsu.getMainHandItem()) == SHIKAI_MODEL
                && minecraft.getResourceManager().getResource(ZangetsuSpiritRenderer.TEXTURE).isPresent();
    }

    /**
     * Whether Zabimaru stands near, drawn since it came out, in a texture the client has, its snake made on the client
     * with the id after the baboon's and placed at its back there, as the server places it. The snake is placed as the
     * baboon moves, before its body turns that tick, so a turning baboon's snake lags its place by a little.
     */
    private static boolean zabimaruOut(Minecraft minecraft) {
        ZabimaruSpirit zabimaru = nearest(minecraft, ZabimaruSpirit.class, 16.0, spirit -> true);
        if (zabimaru == null || ZabimaruSpiritRenderer.drawnFrames() <= spiritsDrawn
                || minecraft.getResourceManager().getResource(ZabimaruSpiritRenderer.TEXTURE).isEmpty()) {
            return false;
        }
        Vec3 back = ZabimaruSpirit.snakeAt(zabimaru.getX(), zabimaru.getY(), zabimaru.getZ(), zabimaru.yBodyRot);
        return zabimaru.snake().getId() == zabimaru.getId() + 1 && zabimaru.snake().position().distanceTo(back) < SNAKE_TRAIL;
    }

    /** Whether no living spirit of this kind is near: one killed lies dying for a second before it is gone. */
    private static <T extends Entity> boolean spiritGone(Minecraft minecraft, Class<T> kind) {
        return nearest(minecraft, kind, 16.0, Entity::isAlive) == null;
    }

    /**
     * Has the soul, on the server thread, strike with its blade in hand a still iron golem hung in the air
     * {@link #LASHED_AHEAD} blocks along its look: a blow from beyond arm's length, which brings out its serpent by the
     * game's own way, the blow's damage event. The golem hangs in the air the beat cleared, 2.7 blocks above the soul's
     * eyes and 7.5 north; if anything stands there the run fails, saying where, as a golem in a wall would be hurt.
     */
    private static void lashOnServer(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                IronGolem golem = player == null ? null : EntityType.IRON_GOLEM.create(player.serverLevel());
                if (golem != null) {
                    Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(LASHED_AHEAD));
                    golem.moveTo(at.x, at.y - golem.getBbHeight() / 2.0, at.z, 0.0F, 0.0F);
                    if (!player.serverLevel().noCollision(golem)) {
                        String problem = "the golem Hihiō Zabimaru lashes at would hang in a block at " + golem.position();
                        minecraft.execute(() -> fail(minecraft, problem));
                        return;
                    }
                    golem.setNoAi(true);
                    golem.setNoGravity(true);
                    golem.addTag(LASHED_TAG);
                    player.serverLevel().addFreshEntity(golem);
                    player.attack(golem);
                }
            });
        }
    }

    /**
     * Has the soul, on the server thread, strike every live lure about it with an iron sword put in its hand: a blow of
     * a blade from a soul who sees her, which cuts her stalk, or brings out the body of one laid alone. Every body about
     * is then stilled, as a summon's {@link #STILL} would be. A blow by hand would need the lure under the cursor.
     */
    private static void strikeLuresOnServer(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                if (player != null) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                    AABB about = player.getBoundingBox().inflate(SUMMONED_RANGE);
                    player.level().getEntitiesOfClass(GrandFisherLure.class, about, GrandFisherLure::isAlive)
                            .forEach(player::attack);
                    player.level().getEntitiesOfClass(GrandFisher.class, about, GrandFisher::isAlive)
                            .forEach(body -> body.setNoAi(true));
                }
            });
        }
    }

    /** Lays a lure alone on the server, {@link #LAID_AHEAD} blocks north of the soul and facing it, as the ambush does. */
    private static void layLureOnServer(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                if (player != null) {
                    GrandFisherLure.grow(player.serverLevel(), player.position().add(0.0, 0.0, -LAID_AHEAD), 0.0F);
                }
            });
        }
    }

    /** The live lure about the soul laid alone, with no body yet, unhidden on its client; null for none. */
    @Nullable
    private static GrandFisherLure waitingLure(Minecraft minecraft) {
        return nearest(minecraft, GrandFisherLure.class, SUMMONED_RANGE,
                lure -> lure.isAlive() && lure.isWaiting() && !ClientSouls.isHiddenFromViewer(lure));
    }

    /** The live lure about the soul on her stalk, her live body known, both unhidden on its client; null for none. */
    @Nullable
    private static GrandFisherLure linkedLure(Minecraft minecraft) {
        return nearest(minecraft, GrandFisherLure.class, SUMMONED_RANGE, lure -> lure.isAlive() && !lure.isSevered()
                && lure.body() != null && lure.body().isAlive() && !ClientSouls.isHiddenFromViewer(lure)
                && !ClientSouls.isHiddenFromViewer(lure.body()));
    }

    /**
     * Sets every live Shrieker about the soul on the server on that soul, on the server thread, and has it act: a still
     * Shrieker's own fight never sets it on anyone.
     */
    private static void onServerShrieker(Minecraft minecraft, Consumer<Shrieker> act) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server != null) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                if (player != null) {
                    player.level().getEntitiesOfClass(Shrieker.class, player.getBoundingBox().inflate(SUMMONED_RANGE),
                            Shrieker::isAlive).forEach(shrieker -> {
                        shrieker.setTarget(player);
                        act.accept(shrieker);
                    });
                }
            });
        }
    }

    /**
     * Whether a leech is near and every leech near clings to the local player, unhidden, as its client knows: by the
     * synced bearer, and set by the client itself behind the player's body, within a block of it.
     */
    private static boolean leechesCling(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.yBodyRot);
        List<ShriekerLeech> leeches = minecraft.level.getEntitiesOfClass(ShriekerLeech.class,
                player.getBoundingBox().inflate(SUMMONED_RANGE), Entity::isAlive);
        return !leeches.isEmpty() && leeches.stream().allMatch(leech -> {
            Vec3 off = leech.position().subtract(player.position());
            return leech.bearer() == player && !ClientSouls.isHiddenFromViewer(leech)
                    && off.x * ahead.x + off.z * ahead.z < 0.0 && off.horizontalDistance() < 1.0;
        });
    }

    /**
     * Whether the player stands where a gate sets a soul it does not guide: in the Dangai on a lane's floor, down its
     * middle, a step from the rock behind it, the Kōryū's two walls on either side.
     */
    private static boolean atLaneStart(Minecraft minecraft, LocalPlayer player) {
        int lane = Mth.floor(player.getX()) >> 4;
        Block koryu = ModBlocks.KORYU.get();
        return minecraft.level.dimension() == BleachWorlds.DANGAI && player.onGround()
                && Math.abs(player.getY() - DangaiPlan.FLOOR_Y) < 0.01
                && Math.abs(player.getX() - DangaiPlan.laneX(lane)) < 0.01 && player.getZ() < 2.0
                && minecraft.level.getBlockState(laneWall(lane, DangaiPlan.WEST_WALL, player)).is(koryu)
                && minecraft.level.getBlockState(laneWall(lane, DangaiPlan.EAST_WALL, player)).is(koryu);
    }

    /** The block of this wall of the lane level with the player's feet. */
    private static BlockPos laneWall(int lane, int wall, LocalPlayer player) {
        return BlockPos.containing((lane << 4) + wall, DangaiPlan.FLOOR_Y, player.getZ());
    }

    /** The blocks where the lane the player is in should have its walls, for a failure to name. */
    private static String laneWalls(Minecraft minecraft, LocalPlayer player) {
        int lane = Mth.floor(player.getX()) >> 4;
        return minecraft.level.getBlockState(laneWall(lane, DangaiPlan.WEST_WALL, player)) + " and "
                + minecraft.level.getBlockState(laneWall(lane, DangaiPlan.EAST_WALL, player));
    }

    /**
     * Where the Garganta home sets the soul down: the bottom centre of the block it last left the Overworld from by a
     * gate, the third gate's, which stood 2 blocks south of where the gate home had set it.
     */
    private static Vec3 gargantaHome() {
        return Vec3.atBottomCenterOf(BlockPos.containing(returnTo).south(2));
    }

    /**
     * Whether a Garganta of size 1 has begun to open 1.8 blocks south of the player, seen and level with its feet. Its
     * opening is enough, not its full width ten ticks on, so the window allows a server as late as the Senkaimon's do.
     */
    private static boolean riftAhead(Minecraft minecraft, LocalPlayer player) {
        GargantaRift rift = nearest(minecraft, GargantaRift.class, 4.0, seen -> !ClientSouls.isHiddenFromViewer(seen));
        return rift != null && rift.openness(0.0F) > 0.0F && Math.abs(rift.size() - 1.0F) < 0.01
                && Math.abs(rift.getX() - player.getX()) < 0.3 && Math.abs(rift.getZ() - (player.getZ() + RIFT_AHEAD)) < 0.3
                && Math.abs(rift.getY() - player.getY()) < 0.3;
    }

    /**
     * Whether the player's Senkaimon has reached the client as it should stand: seen, facing south as the player does,
     * two blocks ahead at the feet, 3 wide, 4 tall and a block deep.
     */
    private static boolean gateAhead(Minecraft minecraft, LocalPlayer player) {
        Senkaimon gate = nearest(minecraft, Senkaimon.class, 4.0, seen -> !ClientSouls.isHiddenFromViewer(seen));
        if (gate == null) {
            return false;
        }
        AABB box = gate.getBoundingBox();
        return gate.facing() == Direction.SOUTH
                && Math.abs(gate.getX() - player.getX()) < 0.3 && Math.abs(gate.getZ() - (player.getZ() + 2.0)) < 0.3
                && Math.abs(gate.getY() - player.getY()) < 0.3 && Math.abs(box.getXsize() - 3.0) < 0.01
                && Math.abs(box.getYsize() - 4.0) < 0.01 && Math.abs(box.getZsize() - Senkaimon.THICKNESS) < 0.01;
    }

    /**
     * Whether the client holds the south wall as the plan lays it, on the gap's east side: Sekkiseki to its top, and the
     * gate house in the gap, a plaster pier against the wall and its doorway open by a dark post, closed further in by
     * its great gate, down, with the wicket beside it. The west side's chunk is some 40 chunks into what the client is
     * sent from the lawn spot, too late for a slow runner; the game tests read both sides.
     */
    private static boolean wallStands(ClientLevel level) {
        Block sekkiseki = ModBlocks.SEKKISEKI.get(), plaster = ModBlocks.WHITE_PLASTER.get();
        List<BlockPos> at = wallPlaces();
        // Each pair lies in one chunk, so the block beside the air shows that the air was sent, not missing.
        return level.getBlockState(at.get(0)).is(sekkiseki) && level.getBlockState(at.get(1)).is(plaster)
                && level.getBlockState(at.get(2)).is(Blocks.STRIPPED_DARK_OAK_LOG) && level.getBlockState(at.get(3)).isAir()
                && level.getBlockState(at.get(4)).is(sekkiseki) && level.getBlockState(at.get(5)).isAir()
                && level.getBlockState(at.get(6)).is(ModBlocks.GREAT_GATE.get())
                && level.getBlockState(at.get(7)).is(ModBlocks.WICKET.get());
    }

    /**
     * The blocks {@link #wallStands} reads: in pairs, the wall and the pier at the south gap's east side, the doorway's
     * east post and the air inside it, and the wall's top block east of the gap and the air over it; then the great gate
     * in the gap's middle row and its wicket's lower half, which GateState lays once the house stands.
     */
    private static List<BlockPos> wallPlaces() {
        int z = SeireiteiPlan.SEIREITEI_RADIUS, w = SeireiteiPlan.GATE_HALF_WIDTH, top = SeireiteiPlan.WALL_TOP_Y;
        int door = SeireiteiPlan.GATE_DOOR_HALF_WIDTH;
        return List.of(new BlockPos(w, 90, z), new BlockPos(w - 1, 90, z), new BlockPos(door, 90, z),
                new BlockPos(door - 1, 90, z),
                new BlockPos(16, top - 1, z), new BlockPos(16, top, z),
                new BlockPos(0, 90, SeireiteiPlan.GATE_RADIUS), GateState.wicket(Rukongai.Region.SOUTH.ordinal()));
    }

    /**
     * What the client holds at each place {@link #wallStands} reads, or that its chunk has not come, for a failure. A
     * client level says it has every chunk, so its chunk cache is asked.
     */
    private static String wallSeen(ClientLevel level) {
        return wallPlaces().stream().map(pos -> pos.toShortString() + " " + (level.getChunkSource()
                .hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))
                ? BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()) : "unloaded"))
                .collect(Collectors.joining(", "));
    }

    /**
     * Whether the clock waits a tick before the last tick of the Senkaimon's arrival check or of the lawn's wall check,
     * for what a server stalled by the crossing or behind sends late, before the gate home's press, for the first
     * gate's wait that such a server has not yet run, or before the step into the Garganta, for the tear's first tick;
     * and before the last tick of each of the Gate of Hell's last three windows, so a stalled server's Gate and the
     * windows move together; before the last tick of each Bankai's first window, for one a slow server has not yet
     * let settle; and before the last tick of each of the spirits' windows, for a
     * spirit a slow server has not yet brought out or taken away, and of the trial's, the Tenshintai's, the Vasto
     * Lorde's, Runuganga's, each table beat's ({@link #windowWaits}) and Grimmjow's arts', for its blades, the doll and the
     * bosses likewise, and for the seat in the Gotei 13, given and given up, the officer and the Captain-Commander, come,
     * answering and gone, his witnesses, come and gone, and the badge and the haori, on and off; and before the checks of the
     * games' pages ({@link #pageLate}). Past
     * {@link #SERVER_WAIT_TICKS} it goes on, and the check fails as before.
     */
    private static boolean waitsForServer(Minecraft minecraft, LocalPlayer player) {
        boolean late = ticksInWorld == COURT_BY_TICK - 1 && !atCourt(minecraft, player)
                || ticksInWorld == WALL_BY_TICK - 1 && !wallStands(minecraft.level)
                || ticksInWorld == GATE_HOME_PRESS_TICK - 1 && !serverGateReady(minecraft)
                || ticksInWorld == GARGANTA_STEP_IN_TICK - 1 && !serverRiftTicked(minecraft)
                || ticksInWorld == HELL_GATE_AT + 64 && !windowsPassed.contains(HELL_GATE_AT + 3) && !gateRose(minecraft)
                || ticksInWorld == HELL_GATE_AT + 109 && !windowsPassed.contains(HELL_GATE_AT + 4) && !gateDraws(minecraft)
                || ticksInWorld == HELL_GATE_AT + 117 && !windowsPassed.contains(HELL_GATE_AT + 5) && !gateTook(minecraft)
                || ticksInWorld == BANKAI_AT + 74 && !windowsPassed.contains(BANKAI_AT + 51)
                && !inTensaZangetsu(minecraft, player)
                || ticksInWorld == HIHIO_AT + 74 && !windowsPassed.contains(HIHIO_AT + 51)
                && !inHihioZabimaru(minecraft, player)
                || ticksInWorld == SPIRITS_AT + 39 && !windowsPassed.contains(SPIRITS_AT + 2) && !zangetsuOut(minecraft)
                || ticksInWorld == SPIRITS_AT + 57 && !windowsPassed.contains(SPIRITS_AT + 46)
                && !spiritGone(minecraft, ZangetsuSpirit.class)
                || ticksInWorld == SPIRITS_AT + 99 && !windowsPassed.contains(SPIRITS_AT + 62) && !zabimaruOut(minecraft)
                || ticksInWorld == SPIRITS_AT + 117 && !windowsPassed.contains(SPIRITS_AT + 106)
                && !spiritGone(minecraft, ZabimaruSpirit.class)
                || ticksInWorld == BLADES_AT + 49 && !windowsPassed.contains(BLADES_AT + 2) && !bladesStand(minecraft)
                || ticksInWorld == BLADES_AT + 99 && !windowsPassed.contains(BLADES_AT + 61)
                && count(minecraft, TrialBlade.class, 32.0) != 0
                || ticksInWorld == TENSHINTAI_AT + 49 && !windowsPassed.contains(TENSHINTAI_AT + 3) && !dollStands(minecraft)
                || ticksInWorld == TENSHINTAI_AT + 99 && !windowsPassed.contains(TENSHINTAI_AT + 61)
                && count(minecraft, Tenshintai.class, 32.0) != 0
                || ticksInWorld == VASTO_LORDE_AT + 34 && !windowsPassed.contains(VASTO_LORDE_AT + 2)
                && !vastoLordeSeen(minecraft)
                || ticksInWorld == VASTO_LORDE_AT + 99 && !windowsPassed.contains(VASTO_LORDE_AT + 44)
                && nearest(minecraft, VastoLorde.class, SUMMONED_RANGE, VastoLorde::isAlive) != null
                || ticksInWorld == RUNUGANGA_AT + 34 && !windowsPassed.contains(RUNUGANGA_AT + 2)
                && !runugangaSeen(minecraft)
                || ticksInWorld == RUNUGANGA_AT + 69 && !windowsPassed.contains(RUNUGANGA_AT + 44)
                && !runugangaSoaked(minecraft)
                || WINDOWS.stream().anyMatch(window -> windowWaits(minecraft, window))
                || ticksInWorld == LABORATORY_AT + 38 && !windowsPassed.contains(LABORATORY_AT + 5)
                && furnishings(minecraft, true).size() < 3
                || ticksInWorld == LABORATORY_AT + 99 && !windowsPassed.contains(LABORATORY_AT + 65)
                && !furnishings(minecraft, false).isEmpty()
                || ticksInWorld == LABORATORY_AT + 38 && !windowsPassed.contains(LABORATORY_AT + 6)
                && copyOf(minecraft, true) == null
                || ticksInWorld == LABORATORY_AT + 99 && !windowsPassed.contains(LABORATORY_AT + 66)
                && copyOf(minecraft, false) != null
                || ticksInWorld == LABORATORY_AT + 38 && !windowsPassed.contains(LABORATORY_AT + 7)
                && titereOf(minecraft, true) == null
                || ticksInWorld == LABORATORY_AT + 99 && !windowsPassed.contains(LABORATORY_AT + 67)
                && titereOf(minecraft, false) != null
                || ticksInWorld == ZOMMARI_AT + 38 && !windowsPassed.contains(ZOMMARI_AT + 5)
                && imageOf(minecraft, true) == null
                || ticksInWorld == ZOMMARI_AT + 99 && !windowsPassed.contains(ZOMMARI_AT + 65)
                && imageOf(minecraft, false) != null
                || ticksInWorld == NNOITRA_AT + 38 && !windowsPassed.contains(NNOITRA_AT + 5)
                && NamedEspadaRenderer.armsRaisedIn(seenAs[0]) != 1
                || ticksInWorld == NNOITRA_AT + 38 && !windowsPassed.contains(NNOITRA_AT + 8)
                && NamedEspadaRenderer.armsRaisedIn(seenAs[2]) != 5
                || ticksInWorld == NNOITRA_AT + 38 && !windowsPassed.contains(NNOITRA_AT + 6)
                && !crescentOut(minecraft, true)
                || ticksInWorld == NNOITRA_AT + 99 && !windowsPassed.contains(NNOITRA_AT + 65)
                && crescentOut(minecraft, false)
                || ticksInWorld == NNOITRA_AT + 38 && !windowsPassed.contains(NNOITRA_AT + 7)
                && !teslaBeside(minecraft, true)
                || ticksInWorld == NNOITRA_AT + 38 && !windowsPassed.contains(NNOITRA_AT + 9) && !bruteBeside(minecraft)
                || ticksInWorld == NNOITRA_AT + 99 && !windowsPassed.contains(NNOITRA_AT + 66)
                && teslaBeside(minecraft, false)
                || ticksInWorld == ULQUIORRA_AT + 38 && !windowsPassed.contains(ULQUIORRA_AT + 5)
                && (NamedEspadaRenderer.armsRaisedIn(seenAs[0]) != 1 || !NamedEspadaRenderer.raisedIn(seenAs[2]))
                || ticksInWorld == ULQUIORRA_AT + 59 && !windowsPassed.contains(ULQUIORRA_AT + 42) && !ulquiorraFades()
                || ticksInWorld == HARRIBEL_AT + 38 && !windowsPassed.contains(HARRIBEL_AT + 5) && !hollowLit(minecraft)
                || ticksInWorld == HARRIBEL_AT + 38 && !windowsPassed.contains(HARRIBEL_AT + 6) && !waterLies(minecraft)
                || ticksInWorld == HARRIBEL_AT + 38 && !windowsPassed.contains(HARRIBEL_AT + 7)
                && !TiburonWaterRenderer.wallDrawn
                || ticksInWorld == STARRK_AT + 37 && !windowsPassed.contains(STARRK_AT + 5) && !lilynetteDucks(minecraft)
                || ticksInWorld == STARRK_AT + 36 && !windowsPassed.contains(STARRK_AT + 6) && PackWolfRenderer.drawn == 0
                || ticksInWorld == PETALS_AT + 57 && !windowsPassed.contains(PETALS_AT + 36) && !petalsFly(minecraft, player)
                || ticksInWorld == PETALS_AT + 80 && IceDragonRenderer.longest < IceDragonRenderer.SEGMENTS
                || ticksInWorld == PETALS_AT + 86 && !windowsPassed.contains(PETALS_AT + 84) && !putAway(minecraft, player)
                || ticksInWorld == KAGEYOSHI_AT + 20 && !windowsPassed.contains(KAGEYOSHI_AT + 2)
                && !personOut(minecraft, SENBONZAKURA)
                || ticksInWorld == KAGEYOSHI_AT + 34 && !windowsPassed.contains(KAGEYOSHI_AT + 29)
                && !inKageyoshi(minecraft, player)
                || ticksInWorld == KAGEYOSHI_AT + 49 && !windowsPassed.contains(KAGEYOSHI_AT + 39)
                && !cloudsFly(minecraft, player)
                || ticksInWorld == KAGEYOSHI_AT + 55 && !windowsPassed.contains(KAGEYOSHI_AT + 52)
                && modelOf(player.getMainHandItem()) != SENBONZAKURA
                || ticksInWorld == HYORINMARU_AT + 24 && !windowsPassed.contains(HYORINMARU_AT + 2) && !dragonOut(minecraft)
                || ticksInWorld == HYORINMARU_AT + 44 && !windowsPassed.contains(HYORINMARU_AT + 33) && !inDaiguren(player)
                || ticksInWorld == SHIRAYUKI_AT + 24 && !windowsPassed.contains(SHIRAYUKI_AT + 2)
                && !personOut(minecraft, SHIRAYUKI)
                || ticksInWorld == SHIRAYUKI_AT + 44 && !windowsPassed.contains(SHIRAYUKI_AT + 33)
                && !inHakka(minecraft, player)
                || ticksInWorld == SHIRAYUKI_AT + 79 && !windowsPassed.contains(SHIRAYUKI_AT + 48) && !thaws(player)
                || ticksInWorld == SHIRAYUKI_AT + 85 && !windowsPassed.contains(SHIRAYUKI_AT + 82) && thaws(player)
                || ticksInWorld == KAMISHINI_AT + 20 && !windowsPassed.contains(KAMISHINI_AT + 2)
                && !personOut(minecraft, SHINSO)
                || ticksInWorld == KAMISHINI_AT + 49 && !windowsPassed.contains(KAMISHINI_AT + 39)
                && !runsOut(minecraft, player)
                || ticksInWorld == KAMISHINI_AT + 65 && !windowsPassed.contains(KAMISHINI_AT + 52)
                && modelOf(player.getMainHandItem()) != SHINSO
                || ticksInWorld == KONJIKI_AT + 20 && !windowsPassed.contains(KONJIKI_AT + 2)
                && !personOut(minecraft, ASHISOGI)
                || ticksInWorld == KONJIKI_AT + 44 && !windowsPassed.contains(KONJIKI_AT + 33)
                && !konjikiOut(minecraft, player)
                || ticksInWorld == KONJIKI_AT + 55 && !windowsPassed.contains(KONJIKI_AT + 47)
                && modelOf(player.getMainHandItem()) != ASHISOGI
                || ticksInWorld == ZANKA_AT + 20 && !windowsPassed.contains(ZANKA_AT + 2)
                && !personOut(minecraft, RYUJIN)
                || ticksInWorld == ZANKA_AT + 44 && !windowsPassed.contains(ZANKA_AT + 33) && !cuts(minecraft, player)
                || ticksInWorld == ZANKA_AT + 55 && !windowsPassed.contains(ZANKA_AT + 47)
                && modelOf(player.getMainHandItem()) != RYUJIN
                || ticksInWorld == KOJO_AT + 20 && !windowsPassed.contains(KOJO_AT + 2)
                && !personOut(minecraft, KAZESHINI)
                || ticksInWorld == KOJO_AT + 44 && !windowsPassed.contains(KOJO_AT + 33) && !sunOut(minecraft, player)
                || ticksInWorld == KOJO_AT + 55 && !windowsPassed.contains(KOJO_AT + 47)
                && modelOf(player.getMainHandItem()) != KAZESHINI
                || ticksInWorld == PLAY_AT + 20 && !windowsPassed.contains(PLAY_AT + 2) && !personOut(minecraft, KATEN)
                || ticksInWorld == PLAY_AT + 44 && !windowsPassed.contains(PLAY_AT + 33)
                && modelOf(player.getMainHandItem()) != KATEN + 2
                || ticksInWorld == PLAY_AT + 55 && !windowsPassed.contains(PLAY_AT + 47)
                && modelOf(player.getMainHandItem()) != KATEN
                || ticksInWorld == DRAGON_AT + 20 && !windowsPassed.contains(DRAGON_AT + 2)
                && !personOut(minecraft, HOZUKIMARU)
                || ticksInWorld == DRAGON_AT + 44 && !windowsPassed.contains(DRAGON_AT + 33) && !axeOut(minecraft, player)
                || ticksInWorld == DRAGON_AT + 55 && !windowsPassed.contains(DRAGON_AT + 47)
                && modelOf(player.getMainHandItem()) != HOZUKIMARU
                || ticksInWorld == GIANT_AT + 20 && !windowsPassed.contains(GIANT_AT + 2) && !personOut(minecraft, TENKEN)
                || ticksInWorld == GIANT_AT + 44 && !windowsPassed.contains(GIANT_AT + 33) && !giantSweeps(minecraft, player)
                || ticksInWorld == GIANT_AT + 55 && !windowsPassed.contains(GIANT_AT + 47)
                && modelOf(player.getMainHandItem()) != TENKEN
                || ticksInWorld == DOME_AT + 20 && !windowsPassed.contains(DOME_AT + 2) && !personOut(minecraft, SUZUMUSHI)
                || ticksInWorld == DOME_AT + 44 && !windowsPassed.contains(DOME_AT + 33) && !domeUp(minecraft, player)
                || ticksInWorld == DOME_AT + 55 && !windowsPassed.contains(DOME_AT + 47)
                && modelOf(player.getMainHandItem()) != SUZUMUSHI
                || ticksInWorld == FLOWER_AT + 20 && !windowsPassed.contains(FLOWER_AT + 2) && !personOut(minecraft, SAKANADE)
                || ticksInWorld == FLOWER_AT + 44 && !windowsPassed.contains(FLOWER_AT + 33) && !flowerUp(minecraft, player)
                || ticksInWorld == FLOWER_AT + 55 && !windowsPassed.contains(FLOWER_AT + 47)
                && modelOf(player.getMainHandItem()) != SAKANADE
                || ticksInWorld == TROUPE_AT + 20 && !windowsPassed.contains(TROUPE_AT + 2) && !personOut(minecraft, KINSHARA)
                || ticksInWorld == TROUPE_AT + 44 && !windowsPassed.contains(TROUPE_AT + 33) && !troupeUp(minecraft, player)
                || ticksInWorld == TROUPE_AT + 55 && !windowsPassed.contains(TROUPE_AT + 47)
                && modelOf(player.getMainHandItem()) != KINSHARA
                || ticksInWorld == FISTS_AT + 20 && !windowsPassed.contains(FISTS_AT + 2) && !personOut(minecraft, TACHIKAZE)
                || ticksInWorld == FISTS_AT + 44 && !windowsPassed.contains(FISTS_AT + 33) && !fistsUp(minecraft, player)
                || ticksInWorld == FISTS_AT + 55 && !windowsPassed.contains(FISTS_AT + 47)
                && modelOf(player.getMainHandItem()) != TACHIKAZE
                || ticksInWorld == GOTEI_AT + 5 && Gotei.unplaced(player.getData(SoulAttachments.SOUL))
                || ticksInWorld == GOTEI_AT + 13 && !Gotei.unplaced(player.getData(SoulAttachments.SOUL))
                || ticksInWorld == OFFICER_AT + 13 && !windowsPassed.contains(OFFICER_AT + 2) && !officerDrawn(minecraft)
                || ticksInWorld == OFFICER_AT + 25 && !greets(minecraft, "officer")
                || ticksInWorld == OFFICER_AT + 43 && !spiritGone(minecraft, DivisionOfficer.class)
                || ticksInWorld == BADGE_AT + 13 && !badgeShows(minecraft, player)
                || ticksInWorld == BADGE_AT + 26 && ClientSouls.appearance(player).goteiLook() != 0
                || ticksInWorld == HAORI_AT + 13 && !haoriShows(minecraft, player)
                || ticksInWorld == HAORI_AT + 30 && ClientSouls.appearance(player).goteiLook() != 0
                || ticksInWorld == COMMANDER_AT + 8 && !windowsPassed.contains(COMMANDER_AT + 1) && !commanderDrawn(minecraft)
                || ticksInWorld == COMMANDER_AT + 16 && !greets(minecraft, "commander")
                || ticksInWorld == COMMANDER_AT + 23 && !spiritGone(minecraft, DivisionOfficer.class)
                || ticksInWorld == WITNESSES_AT + 8 && !windowsPassed.contains(WITNESSES_AT + 1)
                && !officerDrawn(minecraft, each -> each.person() == DivisionOfficer.Person.KYORAKU)
                || ticksInWorld == WITNESSES_AT + 18 && !windowsPassed.contains(WITNESSES_AT + 11)
                && !officerDrawn(minecraft, each -> each.person() == DivisionOfficer.Person.UKITAKE)
                || ticksInWorld == WITNESSES_AT + 23 && !spiritGone(minecraft, DivisionOfficer.class)
                || ticksInWorld == BODY_AT + 15 && !windowsPassed.contains(BODY_AT + 2) && !bodyLies(minecraft, player)
                || ticksInWorld == BODY_AT + 27 && !windowsPassed.contains(BODY_AT + 20) && !backInBody(minecraft, player)
                || ticksInWorld == FULLBRING_AT + 16 && !windowsPassed.contains(FULLBRING_AT + 5)
                && !inCompleteFullbring(minecraft, player)
                || ticksInWorld == FULLBRING_AT + 27 && !windowsPassed.contains(FULLBRING_AT + 19) && !outOfFullbring(player)
                || ticksInWorld == ADVANCED_AT + 27 && !windowsPassed.contains(ADVANCED_AT + 14)
                && !imageLeft(minecraft, player)
                || ticksInWorld == SENKA_AT + 33 && !windowsPassed.contains(SENKA_AT + 15)
                && !steppedBehind(minecraft, player)
                || ticksInWorld == SHUNKO_AT + 24 && !windowsPassed.contains(SHUNKO_AT + 9) && !ShunkoLayer.shows(player)
                || ticksInWorld == SHUNKO_AT + 43 && !windowsPassed.contains(SHUNKO_AT + 35) && ShunkoLayer.shows(player)
                || maskLate()
                || ticksInWorld == HELL_AT + 97 && !windowsPassed.contains(HELL_AT + 64) && sinnersLate(minecraft)
                || ticksInWorld == HELL_AT + 131 && !windowsPassed.contains(HELL_AT + 102) && !KushanadaRenderer.drawn
                || ticksInWorld == HELL_AT + 237 && !windowsPassed.contains(HELL_AT + 210) && HellHookRenderer.drawn < 2
                || ticksInWorld == HELL_AT + 207 && !windowsPassed.contains(HELL_AT + 105) && !gateStandsOpen(minecraft)
                || ticksInWorld == HELL_AT + 59 && !windowsPassed.contains(HELL_AT + 5) && !inHell(minecraft, player)
                || ticksInWorld == WAR_AT + 37 && !windowsPassed.contains(WAR_AT + 4)
                && !warDrawn()
                || ticksInWorld == KNIGHTS_AT + 37 && !windowsPassed.contains(KNIGHTS_AT + 4) && !knightsDrawn()
                || ticksInWorld == SHADOW_AT + 59 && !windowsPassed.contains(SHADOW_AT + 5) && !inShadow(minecraft, player)
                || ticksInWorld == SHADOW_AT + 98 && !windowsPassed.contains(SHADOW_AT + 84) && ShadowPoolRenderer.drawn == 0
                || ticksInWorld == SHADOW_AT + 164 && !windowsPassed.contains(SHADOW_AT + 102)
                && minecraft.level.dimension() == BleachWorlds.SCHATTEN_BEREICH
                || ticksInWorld == PALACE_AT + 59 && !windowsPassed.contains(PALACE_AT + 5) && !inPalace(minecraft, player)
                || ticksInWorld == PALACE_AT + 107 && !windowsPassed.contains(PALACE_AT + 72) && TenchurenRenderer.drawn == 0
                || ticksInWorld == PALACE_AT + 199 && !windowsPassed.contains(PALACE_AT + 110) && player.getVehicle() != null
                || ticksInWorld == PALACE_AT + 242 && !windowsPassed.contains(PALACE_AT + 206) && !RoyalGuardRenderer.DRAWN.contains(RoyalGuard.Person.ICHIBE)
                || ticksInWorld == PALACE_AT + 292 && !windowsPassed.contains(PALACE_AT + 248) && SoulKingRenderer.drawn == 0
                || ticksInWorld == PALACE_AT + 335 && !windowsPassed.contains(PALACE_AT + 296)
                && minecraft.level.dimension() == BleachWorlds.REIOKYU
                || ticksInWorld == WAHRWELT_AT + 59 && !windowsPassed.contains(WAHRWELT_AT + 5) && !inWahrwelt(minecraft, player)
                || ticksInWorld == WAHRWELT_AT + 85 && !windowsPassed.contains(WAHRWELT_AT + 64)
                && minecraft.level.dimension() == BleachWorlds.WAHRWELT
                || ticksInWorld == LINE_UP_AT + 51 && !windowsPassed.contains(LINE_UP_AT + 45)
                && !NamedEspadaRenderer.raisedIn(grimmjowFacing)
                || ticksInWorld == LINE_UP_AT + 57 && !windowsPassed.contains(LINE_UP_AT + 43) && !grimmjowLoosed()
                || ticksInWorld == LINE_UP_AT + 58 && !windowsPassed.contains(LINE_UP_AT + 54)
                && !grimmjowRaked(minecraft)
                || pageLate(minecraft);
        return late && ++serverWaitTicks <= SERVER_WAIT_TICKS;
    }

    /**
     * Whether a page of a game, or one asked for right after it, should be open at the next tick and is not. Such a page has land made,
     * which a small machine feels, and after a long frame the client makes up for several ticks at once, in which no answer can come.
     */
    private static boolean pageLate(Minecraft minecraft) {
        return switch (ticksInWorld + 1) {
            case 268 -> !(minecraft.screen instanceof ArenaScreen);
            case 272 -> !(minecraft.screen instanceof RaceScreen);
            case 276 -> !(minecraft.screen instanceof HuntScreen);
            case 280 -> !(minecraft.screen instanceof RideScreen);
            case 480 -> !(minecraft.screen instanceof HideScreen);
            case 484 -> !(minecraft.screen instanceof SquadScreen);
            case 496 -> !(minecraft.screen instanceof TournamentScreen);
            default -> false;
        };
    }

    /** Whether every one of the Sternritter has been drawn in its Vollständig. */
    private static boolean knightsDrawn() {
        return SternritterRenderer.WINGED.size() == ModEntities.allSternritter().size();
    }

    /** Whether both kinds of soldier and a pillar of blue flame have been drawn. */
    private static boolean warDrawn() {
        return SoldatRenderer.DRAWN.size() == Soldat.Kind.values().length && BluePillarRenderer.drawn > 0;
    }

    /**
     * Whether the Garganta beside the server's soul has ticked since it opened, read on the server; false with none or
     * no server to ask. A tear passes over the souls in it at its first tick, so a client ticking ahead of a stalled
     * server could step in first and never be taken.
     */
    private static boolean serverRiftTicked(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server == null || local == null) {
            return false;
        }
        try {
            return server.submit(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                List<GargantaRift> rifts = player == null ? List.of() : player.level().getEntitiesOfClass(
                        GargantaRift.class, player.getBoundingBox().inflate(4.0), GargantaRift::isPassage);
                return !rifts.isEmpty() && rifts.stream().allMatch(rift -> rift.tickCount > 0);
            }).get(2L, TimeUnit.SECONDS);
        } catch (Exception e) {
            return false;
        }
    }

    /** Whether the server's soul has no Senkaimon wait left to run, read on the server; false with no server to ask. */
    private static boolean serverGateReady(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server == null || local == null) {
            return false;
        }
        try {
            return server.submit(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                return player != null
                        && TravelLogic.cooldownSeconds(SoulLogic.get(player), player.level().getGameTime()) == 0;
            }).get(2L, TimeUnit.SECONDS);
        } catch (Exception e) {
            return false;
        }
    }

    /** Whether the player stands in the Senkaimon's court in Seireitei at y 72, where the gate brings it. */
    private static boolean atCourt(Minecraft minecraft, LocalPlayer player) {
        return minecraft.level.dimension() == BleachWorlds.SOUL_SOCIETY && player.onGround()
                && Math.abs(player.getY() - SeireiteiPlan.PLATEAU_Y) < 0.01
                && horizontalDistance(player.position(), TravelLogic.COURT) < 0.5;
    }

    /** Whether the player stands on Seireitei's lawn at y 72, where {@link #LAWN_TP} sets it. */
    private static boolean onLawn(Minecraft minecraft, LocalPlayer player) {
        return minecraft.level.dimension() == BleachWorlds.SOUL_SOCIETY
                && player.onGround() && Math.abs(player.getY() - SeireiteiPlan.PLATEAU_Y) < 0.01
                && horizontalDistance(player.position(), new Vec3(SOUL_SOCIETY_X, 0.0, SOUL_SOCIETY_Z)) < 0.5;
    }

    /** Whether the client holds the Academy as the plan lays it: its Tailoring Table and its gate's north post. */
    private static boolean academyStands(ClientLevel level) {
        int x = SeireiteiPlan.ACADEMY_X, y = SeireiteiPlan.ACADEMY_FLOOR_Y, z = SeireiteiPlan.ACADEMY_Z;
        return level.getBlockState(new BlockPos(x - 13, y, z + 3)).is(ModBlocks.TAILORING_TABLE.get())
                && level.getBlockState(new BlockPos(x, y, z + 5)).is(Blocks.STRIPPED_DARK_OAK_LOG);
    }

    /**
     * Whether this wall stands as the player's Dankū should: seen, facing south as the player does, two blocks ahead at
     * the feet, 5 wide, 4 tall and a quarter of a block thick.
     */
    private static boolean standsAhead(LocalPlayer player, DankuWall wall) {
        AABB box = wall.getBoundingBox();
        return !ClientSouls.isHiddenFromViewer(wall) && wall.facing() == Direction.SOUTH
                && Math.abs(wall.getX() - player.getX()) < 0.3 && Math.abs(wall.getZ() - (player.getZ() + 2.0)) < 0.3
                && Math.abs(wall.getY() - player.getY()) < 0.3 && Math.abs(box.getXsize() - 5.0) < 0.01
                && Math.abs(box.getYsize() - 4.0) < 0.01 && Math.abs(box.getZsize() - DankuWall.THICKNESS) < 0.01;
    }

    /** Whether the soul's chosen spell, as the client's copy of it has it, is this one. */
    private static boolean chosenIs(SoulData soul, ResourceKey<KidoSpell> key) {
        return soul.shinigami().kido().chosen().equals(Optional.of(key.location()));
    }

    /** The spell as this client's copy of the synced Kidō spells has it, or null if the client never had it. */
    @Nullable
    private static KidoSpell synced(Minecraft minecraft, ResourceKey<KidoSpell> key) {
        return KidoSpell.get(minecraft.level, key.location()).map(Holder.Reference::value).orElse(null);
    }

    /** The spell's trace colour as this client's copy of the spells has it, or -1, which no trace has, without it. */
    private static int colourOf(Minecraft minecraft, ResourceKey<KidoSpell> key) {
        KidoSpell spell = synced(minecraft, key);
        return spell != null ? spell.look().colour() : -1;
    }

    /** The player's own trace of the spell, in its colour as this client's copy has it, once drawn for a tick, or null. */
    @Nullable
    private static CeroBeam ownTrace(Minecraft minecraft, LocalPlayer player, ResourceKey<KidoSpell> key) {
        int colour = colourOf(minecraft, key);
        return ownCero(minecraft, player, beam -> beam.isFired() && beam.colour() == colour && beam.firedAge(0.0F) >= 1.0F);
    }

    /**
     * The player's own trace of a bind, as {@link #ownTrace}, if it runs between these lengths from the hand (so it stopped
     * at what it bound, or ran on), or null.
     */
    @Nullable
    private static CeroBeam ownBind(Minecraft minecraft, LocalPlayer player, ResourceKey<KidoSpell> key, double min,
                                    double max) {
        CeroBeam trace = ownTrace(minecraft, player, key);
        if (trace == null) {
            return null;
        }
        double length = trace.reach().length();
        return length >= min && length <= max ? trace : null;
    }

    /**
     * Whether the player's own trace of a bind is seen as {@link #ownBind} sees it, or was in the level as an action
     * bar line came just before tick {@code from} or later, in the spell's colour and between these lengths. The call
     * follows the trace in the tick it is drawn, so a trace a hitch let come and go between two ticks, which no tick
     * sees, is still seen; a line handled late in a hitch counts from the tick before the hitch, so it never seems
     * later than it came.
     */
    private static boolean bindSeen(Minecraft minecraft, LocalPlayer player, ResourceKey<KidoSpell> key, double min,
                                    double max, int from) {
        if (ownBind(minecraft, player, key, min, max) != null) {
            return true;
        }
        CeroBeam trace = traceAtCall;
        double length = trace == null ? -1.0 : trace.reach().length();
        if (trace == null || traceAtCallTick < from || trace.colour() != colourOf(minecraft, key) || length < min
                || length > max) {
            return false;
        }
        BleachMod.LOGGER.info("Smoke test: the {} trace came and went between two ticks; seen as its call came at {}",
                key.location(), traceAtCallTick);
        return true;
    }

    /**
     * How far the player's last trace seen as a call came ran, and what stands within 8 blocks of the player and where,
     * for a failed bind to name: whether it missed its villager, or met something nearer.
     */
    private static String lastTrace(Minecraft minecraft, LocalPlayer player) {
        String ran = traceAtCall == null ? "no trace was seen as a call came"
                : String.format(Locale.ROOT, "the last trace seen as a call came, before %d, ran %.1f blocks",
                        traceAtCallTick, traceAtCall.reach().length());
        String near = minecraft.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0),
                        body -> body != player).stream()
                .map(body -> String.format(Locale.ROOT, "%s %.1f east and %.1f south", body.getType().toShortString(),
                        body.getX() - player.getX(), body.getZ() - player.getZ()))
                .collect(Collectors.joining(", "));
        return ran + "; near: " + (near.isEmpty() ? "nothing" : near);
    }

    /** The spell's incantation at this place in its list, as this client's copy of it has it, or null without one. */
    @Nullable
    private static String incantation(Minecraft minecraft, ResourceKey<KidoSpell> key, int index) {
        KidoSpell spell = synced(minecraft, key);
        return spell != null && index < spell.incantations().size() ? spell.incantations().get(index) : null;
    }

    /** Whether the action bar names this spell as the chosen one, in the line built from this client's copy of it. */
    private static boolean chosenShown(Minecraft minecraft, ResourceKey<KidoSpell> key) {
        KidoSpell spell = synced(minecraft, key);
        return spell != null && actionBarShows(Component.translatable("message.bleach.kido.chosen", spell.title()));
    }

    /**
     * Whether the action bar shows this spell's call, as its caster calls it out, in the line built from this client's
     * copy of it; false while the client has no copy.
     */
    private static boolean callShown(Minecraft minecraft, ResourceKey<KidoSpell> key) {
        KidoSpell spell = synced(minecraft, key);
        return spell != null && actionBarShows(spell.call());
    }

    /**
     * Whether the action bar shows Kaidō begun, on another or on oneself, in the line built from this client's copy of
     * it; false while the client has no copy.
     */
    private static boolean healShown(Minecraft minecraft, boolean self) {
        KidoSpell spell = synced(minecraft, KidoSpell.KAIDO);
        return spell != null && actionBarShows(
                Component.translatable(self ? KidoHeal.BEGUN_SELF_KEY : KidoHeal.BEGUN_KEY, spell.title()));
    }

    /** The health of the villager nearest the player within 4 blocks, as this client has it, for a failure to name. */
    private static String villagerHealth(Minecraft minecraft) {
        Villager villager = nearest(minecraft, Villager.class, 4.0, Villager::isAlive);
        return villager == null ? "no villager in 4 blocks" : String.valueOf(villager.getHealth());
    }

    /**
     * What the integrated server says of the pass into the third gate, read on its own thread, for a failure to name: its
     * ticks since the tp, where it has the player, the player's portal state, and each gate within 4 blocks. A server
     * thread busy for 2 seconds, as in a long load, reads as unread.
     */
    private static String serverPass(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server == null || local == null) {
            return "no server";
        }
        try {
            return server.submit(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                if (player == null) {
                    return "no server player";
                }
                ServerLevel level = player.serverLevel();
                StringBuilder out = new StringBuilder((server.getTickCount() - thirdGateTpTick) + " ticks since the tp, in "
                        + level.dimension().location() + " at " + player.position() + ", changing world "
                        + player.isChangingDimension() + ", portal cooldown " + player.getPortalCooldown() + ", portal "
                        + (player.portalProcess == null ? "none" : "time " + player.portalProcess.getPortalTime()
                                + (player.portalProcess.isInsidePortalThisTick() ? " inside" : " not inside"))
                        + ", guided " + TravelLogic.guided(player) + ", riding " + player.isPassenger() + ", gates:");
                for (Senkaimon gate : level.getEntitiesOfClass(Senkaimon.class, player.getBoundingBox().inflate(4.0))) {
                    out.append(" at ").append(gate.position()).append(" aged ").append(gate.tickCount).append(", ")
                            .append(gate.endsAt() - level.getGameTime()).append(" ticks left, lane ").append(gate.lane())
                            .append(", ticking ").append(level.isPositionEntityTicking(gate.blockPosition()));
                }
                return out.toString();
            }).get(2L, TimeUnit.SECONDS);
        } catch (Exception e) {
            return "unread (" + e + ")";
        }
    }

    /**
     * What the integrated server says of the player's heal, read on its own thread, for a failure to name: the time,
     * the channel, the eyes and the look, and every creature within 4 blocks with its health.
     */
    private static String serverHeal(Minecraft minecraft) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server == null || local == null) {
            return "no server";
        }
        try {
            return server.submit(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                if (player == null) {
                    return "no server player";
                }
                StringBuilder out = new StringBuilder("time " + player.level().getGameTime() + ", channel "
                        + KidoHeal.channel(SoulLogic.get(player)) + ", eyes " + player.getEyePosition() + ", look "
                        + player.getViewVector(1.0F) + ", near:");
                for (LivingEntity body : player.level().getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(4.0), body -> body != player)) {
                    out.append(' ').append(body).append(" at health ").append(body.getHealth());
                }
                return out.toString();
            }).get(2L, TimeUnit.SECONDS);
        } catch (Exception e) {
            return "unread (" + e + ")";
        }
    }

    /**
     * Holds (or lets go of) the arrival chunks in Soul Society, the Senkaimon court's, the lawn spot's and the Academy's,
     * and the south gap's whose wall and gate house the lawn's wall check reads, on the integrated server with a forced
     * ticket each, which generates them in the background, as the forceload command would not. A ticket reaches a chunk
     * each way, so the Academy's gate and both sides of the gap are held too.
     */
    private static void holdArrival(Minecraft minecraft, boolean hold) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        List<ChunkPos> chunks = List.of(new ChunkPos(BlockPos.containing(TravelLogic.COURT)),
                new ChunkPos(BlockPos.containing(SOUL_SOCIETY_X, SeireiteiPlan.PLATEAU_Y, SOUL_SOCIETY_Z)),
                new ChunkPos(new BlockPos(0, SeireiteiPlan.PLATEAU_Y, SeireiteiPlan.SEIREITEI_RADIUS)),
                new ChunkPos(BlockPos.containing(SeireiteiPlan.ACADEMY_LANDING_X, SeireiteiPlan.ACADEMY_FLOOR_Y,
                        SeireiteiPlan.ACADEMY_LANDING_Z)));
        server.execute(() -> {
            ServerLevel level = server.getLevel(BleachWorlds.SOUL_SOCIETY);
            if (level == null) {
                return;
            }
            for (ChunkPos chunk : chunks) {
                if (hold) {
                    level.getChunkSource().addRegionTicket(TicketType.FORCED, chunk, 1, chunk);
                } else {
                    level.getChunkSource().removeRegionTicket(TicketType.FORCED, chunk, 1, chunk);
                }
            }
        });
    }

    /**
     * Holds (or lets go of) the end of this Dangai lane on the integrated server with a forced ticket, as
     * {@link #holdArrival} does for Soul Society, so it is made in the background before the player is moved there.
     */
    private static void holdLane(Minecraft minecraft, int lane, boolean hold) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null || lane < 0) {
            return;
        }
        heldLane = lane;
        ChunkPos chunk = new ChunkPos(lane, Mth.floor(LANE_END_Z) >> 4);
        server.execute(() -> {
            ServerLevel level = server.getLevel(BleachWorlds.DANGAI);
            if (level == null) {
                return;
            }
            if (hold) {
                level.getChunkSource().addRegionTicket(TicketType.FORCED, chunk, 1, chunk);
            } else {
                level.getChunkSource().removeRegionTicket(TicketType.FORCED, chunk, 1, chunk);
            }
        });
    }

    /**
     * Holds (or lets go of) Seireitei's chunk where the Garganta is torn, the chunk the player arrives in on Hueco Mundo's
     * level ground and the Overworld's chunk the Garganta brings it home to, on the integrated server with a forced ticket
     * each, as {@link #holdArrival} does for Soul Society.
     */
    private static void holdHuecoMundo(Minecraft minecraft, boolean hold) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        ChunkPos there = new ChunkPos(BlockPos.containing(HUECO_MUNDO_X, HuecoMundoPlan.LEVEL_Y, HUECO_MUNDO_Z));
        ChunkPos torn = new ChunkPos(BlockPos.containing(HUECO_MUNDO_X, SeireiteiPlan.PLATEAU_Y, TEAR_FROM_Z));
        ChunkPos home = new ChunkPos(BlockPos.containing(gargantaHome()));
        server.execute(() -> {
            ServerLevel level = server.getLevel(BleachWorlds.HUECO_MUNDO);
            ServerLevel society = server.getLevel(BleachWorlds.SOUL_SOCIETY);
            if (level == null || society == null) {
                return;
            }
            if (hold) {
                society.getChunkSource().addRegionTicket(TicketType.FORCED, torn, 1, torn);
                level.getChunkSource().addRegionTicket(TicketType.FORCED, there, 1, there);
                server.overworld().getChunkSource().addRegionTicket(TicketType.FORCED, home, 1, home);
            } else {
                society.getChunkSource().removeRegionTicket(TicketType.FORCED, torn, 1, torn);
                level.getChunkSource().removeRegionTicket(TicketType.FORCED, there, 1, there);
                server.overworld().getChunkSource().removeRegionTicket(TicketType.FORCED, home, 1, home);
            }
        });
    }

    /**
     * Holds (or lets go of) Hueco Mundo's centre, the 9 by 9 chunks about Las Noches' fifth tower that the court's view
     * needs, with a forced ticket, as {@link #holdArrival} does for Soul Society.
     */
    private static void holdCentre(Minecraft minecraft, boolean hold) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerLevel level = server.getLevel(BleachWorlds.HUECO_MUNDO);
            if (level != null && hold) {
                level.getChunkSource().addRegionTicket(TicketType.FORCED, LasNoches.HOME, 4, LasNoches.HOME);
            } else if (level != null) {
                level.getChunkSource().removeRegionTicket(TicketType.FORCED, LasNoches.HOME, 4, LasNoches.HOME);
            }
        });
    }

    /**
     * Whether the clock waits at a step of the sky beat: at 8720 until the court is drawn under the dome's sky, at 8799
     * until the player stands on the sand again. Past {@link #SKY_WAIT_TICKS} the run fails, saying what it waited on.
     */
    private static boolean skyHeld(Minecraft minecraft, LocalPlayer player) {
        Vec3 sand = new Vec3(HUECO_MUNDO_X, HuecoMundoPlan.LEVEL_Y, HUECO_MUNDO_Z);
        String missing = switch (ticksInWorld) {
            case 8720 -> courtMissing(minecraft, player);
            case 8799 -> standsOn(player, sand)
                    && minecraft.level.getBlockState(player.blockPosition().below()).is(ModBlocks.WHITE_SAND.get()) ? null
                    : "the player never stood on the white sand again at " + sand + " (it is at " + player.position() + ")";
            default -> null;
        };
        if (missing == null) {
            skyWaitTicks = 0;
            return false;
        }
        if (++skyWaitTicks > SKY_WAIT_TICKS) {
            fail(minecraft, missing);
        }
        return true;
    }

    /**
     * What the court still lacks of the dome's sky, or null once the player stands there, the client holds the lining,
     * the tiles and their light, the tint has fully come, the frame's centre is the sky's blue and the floor's light white.
     */
    @Nullable
    private static String courtMissing(Minecraft minecraft, LocalPlayer player) {
        ClientLevel level = minecraft.level;
        if (level.dimension() != BleachWorlds.HUECO_MUNDO || !standsOn(player, COURT)) {
            return "the player never stood in Las Noches' court (it is in " + level.dimension().location() + " at "
                    + player.position() + ")";
        }
        int light = level.getBrightness(LightLayer.BLOCK, COURT_FLOOR.above(2));
        if (!level.getBlockState(COURT_LINING).is(ModBlocks.LAS_NOCHES_SKY.get())
                || !level.getBlockState(COURT_FLOOR).is(ModBlocks.LAS_NOCHES_TILES.get()) || light < LIT_BLOCK) {
            return "the client never held the dome's lining at " + COURT_LINING.toShortString() + " ("
                    + level.getBlockState(COURT_LINING) + ") and the court's tiles at " + COURT_FLOOR.toShortString()
                    + " (" + level.getBlockState(COURT_FLOOR) + ") lit " + LIT_BLOCK + " or more (" + light + ")";
        }
        if (HuecoMundoEffects.tint(0.0F) < 1.0F || HuecoMundoEffects.tint(1.0F) < 1.0F) {
            return "the dome's sky never fully came in the court (its tint " + HuecoMundoEffects.tint(1.0F) + ")";
        }
        int[] sky = centrePixel(minecraft), lit = lightmapCell(minecraft);
        boolean blue = Math.abs(sky[0] - 128) <= 3 && Math.abs(sky[1] - 176) <= 3 && Math.abs(sky[2] - 232) <= 3;
        return blue && Math.abs(lit[0] - lit[2]) <= 2 && lit[0] >= 200 ? null : "under the dome the frame's centre is "
                + Arrays.toString(sky) + ", not the sky's [128, 176, 232], or the floor's light " + Arrays.toString(lit)
                + " is not a bright white";
    }

    /** Whether the player stands on the ground at this spot, within half a block across and at its height. */
    private static boolean standsOn(LocalPlayer player, Vec3 spot) {
        return player.onGround() && horizontalDistance(player.position(), spot) < 0.5
                && Math.abs(player.getY() - spot.y) < 0.01;
    }

    /** The red, green and blue at the centre of the last frame drawn. */
    private static int[] centrePixel(Minecraft minecraft) {
        try (NativeImage frame = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
            return rgb(frame.getPixelRGBA(frame.getWidth() / 2, frame.getHeight() / 2));
        }
    }

    /** The red, green and blue of the lightmap's cell for {@link #LIT_BLOCK} and no sky light, or -1s with no lightmap. */
    private static int[] lightmapCell(Minecraft minecraft) {
        AbstractTexture texture = minecraft.getTextureManager().getTexture(LIGHT_MAP, null);
        NativeImage pixels = texture instanceof DynamicTexture dynamic ? dynamic.getPixels() : null;
        return pixels == null ? new int[] {-1, -1, -1} : rgb(pixels.getPixelRGBA(LIT_BLOCK, 0));
    }

    /** The red, green and blue of a pixel as a NativeImage holds it. */
    private static int[] rgb(int abgr) {
        return new int[] {FastColor.ABGR32.red(abgr), FastColor.ABGR32.green(abgr), FastColor.ABGR32.blue(abgr)};
    }

    /** Whether the integrated server's own copy of the soul has this spell chosen, read on its thread. */
    private static boolean serverChosen(Minecraft minecraft, ResourceKey<KidoSpell> key) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        LocalPlayer local = minecraft.player;
        if (server == null || local == null) {
            return false;
        }
        try {
            return server.submit(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(local.getUUID());
                return player != null && chosenIs(SoulLogic.get(player), key);
            }).get(2L, TimeUnit.SECONDS);
        } catch (Exception e) {
            return false;
        }
    }

    /** Whether one of the server's last chat lines reads as this one, give or take the spaces about it. */
    private static boolean chatShows(@Nullable String line) {
        return line != null && chatLines.stream().anyMatch(seen -> seen.strip().equals(line.strip()));
    }

    /** Whether the chat shows this said aloud in the player's name, as vanilla shows a chat line and the mod a speech. */
    private static boolean spokenBack(LocalPlayer player, @Nullable String text) {
        return text != null && chatShows(Component.translatable("chat.type.text", player.getDisplayName(),
                Component.literal(text)).getString());
    }

    /** The last line the server put on the action bar, for a failure to name the refusal it may have been. */
    private static String lastActionBar() {
        return actionBar == null ? "nothing" : "\"" + actionBar.getString() + "\"";
    }

    /** The last few lines the server put on the action bar, each with the tick it came, for a failure to name. */
    private static String recentActionBar() {
        return actionBarLines.isEmpty() ? "nothing" : String.join(", ", actionBarLines);
    }

    /**
     * Whether the last line the server put on the action bar reads as this one, and came at least two ticks ago: a
     * screenshot shows the last frame drawn, so one taken as the line comes would miss it.
     */
    private static boolean actionBarShows(Component line) {
        return actionBar != null && ticksInWorld - actionBarAt >= 2 && actionBar.getString().equals(line.getString());
    }

    /** Whether an Arrancar NPC the player can see stands within 8 blocks as asked. */
    private static boolean seenNpc(Minecraft minecraft, Predicate<ArrancarNpc> state) {
        return nearest(minecraft, ArrancarNpc.class, 8.0,
                npc -> npc.isAlive() && !ClientSouls.isHiddenFromViewer(npc) && state.test(npc)) != null;
    }

    /** Whether the player is drawn with this Hollow look bit. */
    private static boolean hasLook(LocalPlayer player, int bit) {
        return (ClientSouls.appearance(player).hollowLook() & bit) != 0;
    }

    /** The player's own Cero near it, in the state asked for, or null. */
    @Nullable
    private static CeroBeam ownCero(Minecraft minecraft, LocalPlayer player, Predicate<CeroBeam> state) {
        return nearest(minecraft, CeroBeam.class, SUMMONED_RANGE, beam -> beam.owner() == player && state.test(beam));
    }

    /** Whether every armour slot is empty. */
    private static boolean armourShed(LocalPlayer player) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            if (!player.getItemBySlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The bait finale's cracked sky on the client, once it is at least mostly open, or null. */
    @Nullable
    private static GargantaRift crackedSky(Minecraft minecraft) {
        return nearest(minecraft, GargantaRift.class, 64.0, rift -> rift.size() >= 3.0F && rift.openness(0.0F) >= 0.8F);
    }

    /** The checks of the arts past the third tier, each window from the step it follows. */
    private static void checkArts(Minecraft minecraft, LocalPlayer player, SoulData soul) {
        if (expectWithin(minecraft, 1731, 1750,
                () -> QuincyArtsLogic.gloveMastered(soul) && shows(player, QuincyArtsLogic.LOOK_GLOVE_MASTERED),
                "the mastered Sanrei Glove never reached the client")) {
            shot(minecraft, "sanrei_glove");
        }
        expectWithin(minecraft, 1779, 1795, () -> count(minecraft, HeiligPfeil.class, 48.0) >= 3,
                "the mastered glove loosed no flank arrows");
        if (expectWithin(minecraft, 1807, 1830,
                () -> QuincyArtsLogic.inLetzt(soul) && shows(player, QuincyArtsLogic.LOOK_LETZT), "Letzt Stil never began")) {
            shot(minecraft, "letzt_stil");
        }
        if (expectWithin(minecraft, 1891, 1910, () -> nearest(minecraft, LetztPfeil.class, 64.0, arrow -> true) != null,
                "no Letzt Pfeil reached the client")) {
            shot(minecraft, "letzt_pfeil");
        }
        if (expectWithin(minecraft, 1916, 1935,
                () -> QuincyArtsLogic.isSealed(soul) && shows(player, QuincyArtsLogic.LOOK_SEALED),
                "the seal never reached the client")) {
            shot(minecraft, "quincy_sealed");
        }
        expectWithin(minecraft, 1956, 1975,
                () -> QuincyArtsLogic.isRestored(soul) && shows(player, QuincyArtsLogic.LOOK_GINREI),
                "the restoration never reached the client");
        expectWithin(minecraft, 2006, 2030, () -> count(minecraft, HeiligPfeil.class, 48.0) >= 3,
                "Ginrei Kojaku never streamed");
        if (expectWithin(minecraft, 2066, 2095, () -> count(minecraft, HeiligPfeil.class, 64.0) >= 12,
                "Licht Regen never fell")) {
            shot(minecraft, "licht_regen");
        }
        if (expectWithin(minecraft, 2106, 2130, () -> SeeleSchneiderItem.isFormed(player.getMainHandItem()),
                "the Seele Schneider never formed")) {
            shot(minecraft, "seele_schneider");
        }
        if (expectWithin(minecraft, 2162, 2185, () -> nearest(minecraft, SeeleSchneiderPfeil.class, 32.0, blade -> true) != null,
                "no Seele Schneider was fired")) {
            shot(minecraft, "seele_fired");
        }
        if (expectWithin(minecraft, 2196, 2215,
                () -> nearest(minecraft, GintoCast.class, 16.0, cast -> cast.spell() == GintoSpell.WOLKE) != null,
                "Wolke never formed")) {
            shot(minecraft, "ginto_wolke");
        }
        if (expectWithin(minecraft, 2243, 2265,
                () -> nearest(minecraft, GintoCast.class, 32.0, cast -> cast.spell() == GintoSpell.HEIZEN) != null,
                "Heizen never rose")) {
            shot(minecraft, "heizen");
        }
        expectWithin(minecraft, 2266, 2290,
                () -> subject instanceof LivingEntity struck && (!struck.isAlive() || struck.getHealth() < struck.getMaxHealth()),
                "Heizen did not strike the Hollow");
        if (expectWithin(minecraft, 2301, 2320, () -> QuincyArtsLogic.inVollstandig(soul) && player.mayFly(),
                "Vollständig never gave flight")) {
            shot(minecraft, "vollstandig");
        }
        if (expectWithin(minecraft, 2361, 2375, () -> player.getAbilities().flying && player.getY() > flightFrom + 2.5,
                "Vollständig flight did not lift the player")) {
            shot(minecraft, "vollstandig_flight");
        }
        if (expectWithin(minecraft, 2381, 2400, () -> shows(player, QuincyArtsLogic.LOOK_SKLAVEREI), "Sklaverei never began")) {
            shot(minecraft, "sklaverei");
        }
        expectWithin(minecraft, 2411, 2430, () -> !QuincyArtsLogic.inVollstandig(soul) && !player.mayFly(),
                "Vollständig never ended");
        if (expectWithin(minecraft, 2431, 2480, player::onGround, "the player never landed after Vollständig")) {
            landedAt = ticksInWorld;
        }
        // A few ticks on, so the fall damage, if any, has come back from the server.
        if (landedAt >= 0 && ticksInWorld == landedAt + 5) {
            expect(minecraft, player.getHealth() >= healthBefore, "the landing after Vollständig hurt");
        }
    }

    private static void createWorld(Minecraft minecraft) {
        BleachMod.LOGGER.info("Smoke test: creating a flat world");
        worldAskedAt = System.currentTimeMillis();
        minecraft.options.renderDistance().set(4);
        LevelSettings settings = new LevelSettings("bleach-smoke-test-" + System.currentTimeMillis(),
                GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(settings.levelName(), settings,
                WorldOptions.defaultWithRandomSeed(), ClientSmokeTest::openGround, minecraft.screen);
    }

    /**
     * Vanilla's flat world, but with no structure set. Its preset brings villages and strongholds, and the seed and the
     * spawn are random: one CI run woke in a village, stood its Quincy on a path 1/16 low, and a village block took the
     * Heilig Pfeil meant for the Hollow. Every beat here counts on open grass about the player.
     */
    private static WorldDimensions openGround(RegistryAccess registries) {
        WorldDimensions flat = registries.registryOrThrow(Registries.WORLD_PRESET)
                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
        FlatLevelGeneratorSettings preset =
                ((FlatLevelSource) flat.dimensions().get(LevelStem.OVERWORLD).generator()).settings();
        return flat.replaceOverworldGenerator(registries, new FlatLevelSource(
                preset.withBiomeAndLayers(preset.getLayersInfo(), Optional.of(HolderSet.empty()), preset.getBiome())));
    }

    private static void command(Minecraft minecraft, String command) {
        BleachMod.LOGGER.info("Smoke test: /{}", command);
        minecraft.player.connection.sendCommand(command);
    }

    /**
     * Sends a line to the server's chat as the chat screen does, untrimmed: unsigned on a dev client, which has no chat
     * session, and the integrated server, which enforces no secure profile, takes it so.
     */
    private static void chat(Minecraft minecraft, String text) {
        BleachMod.LOGGER.info("Smoke test: chat {}", text);
        minecraft.player.connection.sendChat(text);
    }

    /** Says the spell's incantation at this place in its list in chat, as the client's copy of it reads, or fails. */
    private static void chant(Minecraft minecraft, ResourceKey<KidoSpell> key, int index) {
        String line = incantation(minecraft, key, index);
        if (line == null) {
            fail(minecraft, "the client's copy of " + key.location() + " has no incantation " + (index + 1) + " to say");
        } else {
            chat(minecraft, line);
        }
    }

    private static void expect(Minecraft minecraft, boolean condition, String problem) {
        if (!condition && !finished) {
            fail(minecraft, problem);
        }
    }

    /**
     * Checks a condition every tick from {@code from} to {@code to}, for something that takes the
     * server a while. It passes the first tick the condition holds, and fails if it never does.
     *
     * @return true on the tick it passes
     */
    private static boolean expectWithin(Minecraft minecraft, int from, int to, BooleanSupplier condition, String problem) {
        if (finished || ticksInWorld < from || ticksInWorld > to || windowsPassed.contains(from)) {
            return false;
        }
        if (condition.getAsBoolean()) {
            windowsPassed.add(from);
            return true;
        }
        if (ticksInWorld == to) {
            fail(minecraft, problem);
        }
        return false;
    }

    /** How many entities of this class are within {@code range} blocks of the player. */
    private static int count(Minecraft minecraft, Class<? extends Entity> type, double range) {
        LocalPlayer player = minecraft.player;
        return minecraft.level.getEntitiesOfClass(type, player.getBoundingBox().inflate(range)).size();
    }

    /** Whether the player's own look, as other players' clients would draw it, has this Quincy arts bit. */
    private static boolean shows(LocalPlayer player, int bit) {
        return (ClientSouls.appearance(player).quincyLook() & bit) != 0;
    }

    private static List<AcademyInstructor> instructorsNear(Minecraft minecraft, double range) {
        LocalPlayer player = minecraft.player;
        return minecraft.level.getEntitiesOfClass(AcademyInstructor.class, player.getBoundingBox().inflate(range),
                instructor -> instructor.distanceTo(player) <= range);
    }

    /** The nearest entity of this class within {@code range} blocks of the player that passes the filter, or null. */
    @Nullable
    private static <T extends Entity> T nearest(Minecraft minecraft, Class<T> type, double range, Predicate<T> filter) {
        LocalPlayer player = minecraft.player;
        T nearest = null;
        double nearestSqr = range * range;
        for (T entity : minecraft.level.getEntitiesOfClass(type, player.getBoundingBox().inflate(range), filter)) {
            double distanceSqr = entity.distanceToSqr(player);
            if (distanceSqr <= nearestSqr) {
                nearest = entity;
                nearestSqr = distanceSqr;
            }
        }
        return nearest;
    }

    /** Turns the player's eyes to a point, as the mouse would. */
    private static void look(Minecraft minecraft, Vec3 target) {
        minecraft.player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
    }

    /** Whether this is a Spider Hollow and not a Hexapodus, which is a kind of Spider Hollow too. */
    private static boolean isSpiderHollow(Entity entity) {
        return entity.getType() == ModEntities.SPIDER_HOLLOW.get();
    }

    /** Takes the living Spider Hollow just in front of the player as the subject, and looks at its mask. */
    private static void aimAtMask(Minecraft minecraft, String problem) {
        subject = nearest(minecraft, SpiderHollow.class, 3.5, spider -> spider.isAlive() && isSpiderHollow(spider));
        expect(minecraft, subject != null, problem);
        if (subject instanceof Hollow hollow) {
            look(minecraft, HollowMask.maskCenter(hollow));
        }
    }

    /** Whether one of each kind of Hollow and a Plus has reached the client nearby, and none is hidden. */
    private static boolean summonedSeen(Minecraft minecraft) {
        List<EntityType<?>> types = List.of(ModEntities.SPIDER_HOLLOW.get(), ModEntities.HEXAPODUS.get(),
                ModEntities.HOUND_HOLLOW.get(), ModEntities.SERPENT_HOLLOW.get(), ModEntities.FISHBONE_D.get(),
                ModEntities.BAT_HOLLOW.get(), ModEntities.BRUTE_HOLLOW.get(), ModEntities.SCORPION_HOLLOW.get(),
                ModEntities.SAND_LIZARD.get(), ModEntities.PLUS.get());
        for (EntityType<?> type : types) {
            if (nearest(minecraft, Entity.class, SUMMONED_RANGE,
                    entity -> entity.getType() == type && !ClientSouls.isHiddenFromViewer(entity)) == null) {
                return false;
            }
        }
        return true;
    }

    /** The nearest Garganta on the client that is at least mostly open, or null. */
    @Nullable
    private static GargantaRift openRift(Minecraft minecraft) {
        return nearest(minecraft, GargantaRift.class, RIFT_RANGE, rift -> rift.openness(0.0F) >= 0.8F);
    }

    /** The Jinzen screen, if it is the one open. */
    @Nullable
    private static JinzenScreen jinzenScreen(Minecraft minecraft) {
        return minecraft.screen instanceof JinzenScreen screen ? screen : null;
    }

    /** The scene the open Jinzen screen shows, or null with no Jinzen screen open. */
    @Nullable
    private static JinzenScene jinzenScene(Minecraft minecraft) {
        JinzenScreen screen = jinzenScreen(minecraft);
        return screen == null ? null : screen.page().scene();
    }

    /** The step of the test the open Jinzen screen waits on, if any. */
    private static Optional<JinzenStep> jinzenStep(Minecraft minecraft) {
        JinzenScreen screen = jinzenScreen(minecraft);
        return screen == null ? Optional.empty() : screen.page().step();
    }

    /** The stack's {@code custom_model_data}, or 0 without one (the plain Asauchi's model). */
    private static int modelOf(ItemStack stack) {
        CustomModelData model = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return model == null ? 0 : model.value();
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        return Math.sqrt((a.x - b.x) * (a.x - b.x) + (a.z - b.z) * (a.z - b.z));
    }

    /** On the page of fun things, chooses this one and presses the button to its own page. */
    private static void open(Minecraft minecraft, FunThing thing) {
        expect(minecraft, minecraft.screen instanceof FunScreen, "the page of fun things was not there to open " + thing);
        if (minecraft.screen instanceof FunScreen page) {
            page.choose(thing);
            expect(minecraft, page.openButton() != null && page.openButton().visible, "the page of fun things had no button for " + thing);
            page.openButton().onPress();
        }
    }

    /** Saves a screenshot to {@code screenshots/} for a person to look over. A failure here is only logged. */
    private static void shot(Minecraft minecraft, String name) {
        lastFrameAt = 0L;
        try {
            Screenshot.grab(minecraft.gameDirectory, "bleach-smoke-" + name + ".png", minecraft.getMainRenderTarget(),
                    message -> BleachMod.LOGGER.info("Smoke test: {}", message.getString()));
        } catch (RuntimeException e) {
            BleachMod.LOGGER.warn("Smoke test: could not save the {} screenshot", name, e);
        }
    }

    private static void fail(Minecraft minecraft, String problem) {
        finished = true;
        BleachMod.LOGGER.error(FAILED + problem);
        logTimes();
        minecraft.stop();
    }
}
