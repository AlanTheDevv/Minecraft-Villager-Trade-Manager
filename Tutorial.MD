# Villager Trade Manager - Easy Guide for Kids! 🎮

Hey there! Welcome to the **Villager Trade Manager** tutorial! This is a special tool for Minecraft servers that lets you control how villagers trade things. Think of it like being the boss of a store where villagers work as clerks!

## What Are Villagers? 🤔

Villagers are those funny-looking people in Minecraft who wear different colored clothes. They live in villages and love to trade! They give you useful items, but they want emeralds (green gems) in return.

**Different villagers wear different clothes and sell different things:**
- 🔨 **Armorer** (purple clothes) - Sells armor and tools
- 🥩 **Butcher** (white apron) - Sells food
- 🗺️ **Cartographer** (monocle) - Sells maps
- ⚕️ **Cleric** (purple/pink) - Sells magical items
- 🌾 **Farmer** (straw hat) - Sells food and crops
- 🎣 **Fisherman** (bucket hat) - Sells fish stuff
- 🏹 **Fletcher** (yellow clothes) - Sells bows and arrows
- 👕 **Leatherworker** (brown clothes) - Sells leather items
- 📚 **Librarian** (white coat) - Sells books and enchanted books
- 🧱 **Mason** (black apron) - Sells stone blocks
- 🐑 **Shepherd** (brown hat) - Sells wool and dyes
- ⚒️ **Toolsmith** (black apron) - Sells tools
- ⚔️ **Weaponsmith** (black apron) - Sells weapons

## How Normal Trading Works 🛒

Normally, villagers trade like this:
1. You give them items (like paper, coal, or food)
2. They give you emeralds
3. Or you give them emeralds and they give you special items

But sometimes you want to change the prices! That's where this plugin helps.

## Getting Started - First Steps! 🚀

### Step 1: Install the Plugin
Ask your server owner to:
1. Download the plugin file
2. Put it in the `plugins` folder
3. Restart the server

### Step 2: Turn It On
Type this command in the game chat:
```
/vt on
```

You'll see: **"Villager trade management activated!"**

### Step 3: Check What's Happening
Type this to see all the settings:
```
/vt status
```

## Fun Things You Can Do! 🎉

### 1. Change Prices - Make Things Cheaper or More Expensive! 💰

**Story Time:** Imagine you want diamond armor to cost only 10 emeralds instead of 30. You can do that!

**How to do it:**
```
/vt setprice armorer diamond_leggings 10
```

This means: "Hey armorer villager, sell diamond leggings for 10 emeralds instead!"

**Examples:**
- Make bread cheaper: `/vt setprice farmer bread 1`
- Make fishing rods expensive: `/vt setprice fisherman fishing_rod 50`
- Make enchanted books cheaper: `/vt setprice librarian enchanted_book 5`

### 2. Stop Selling Bad Items - No More Dangerous Stuff! 🚫

**Story Time:** You don't want players to get diamond swords from villagers because they're too powerful. You can stop villagers from selling them!

**How to ban an item:**
```
/vt banitem diamond_sword
```

Now NO villager will ever sell diamond swords!

**How to allow it again:**
```
/vt unbanitem diamond_sword
```

**See what's banned:**
```
/vt listbanneditems
```

### 3. Make Villagers Restock Faster - More Trading! ⏰

**Story Time:** Normally, villagers can only trade a few times before they need a break. But you can make them restock (get new trades) super fast!

**Turn on fast restock:**
```
/vt instantrestock on
```

Now villagers get new trades right away after you trade with them!

**Turn it off:**
```
/vt instantrestock off
```

### 4. Look at a Villager's Trades - Spy Mode! 👀

**Story Time:** Want to see what a specific villager is selling? Just look at them and use this command!

**How to spy:**
1. Look directly at a villager (get close, about 5 blocks away)
2. Type: `/vt inspectvillager`

You'll see all their trades, like:
- "Farmer sells: 20 wheat for 1 emerald"
- "Farmer buys: 1 emerald for 6 bread"

## Real Examples - Try These! 🎮

### Example 1: Make a Fun Server
```
1. /vt on
2. /vt setprice farmer bread 1     (bread is cheap!)
3. /vt setprice farmer cookie 2    (cookies are cheap too!)
4. /vt banitem diamond_sword       (no powerful swords)
5. /vt instantrestock on           (trade lots!)
```

### Example 2: Hard Survival Server
```
1. /vt on
2. /vt setprice armorer diamond_helmet 50    (armor is expensive!)
3. /vt setprice weaponsmith diamond_sword 100 (weapons cost lots!)
4. /vt setprice farmer bread 10              (food costs more)
5. /vt restock off                           (normal restock only)
```

### Example 3: Creative Building Server
```
1. /vt on
2. /vt banitem enchanted_golden_apple        (no super food)
3. /vt setprice mason stone 1                (building blocks cheap!)
4. /vt setprice mason bricks 1               (bricks cheap too!)
5. /vt instantrestock on                     (build lots!)
```

## Questions Kids Ask! 🤔

### Q: Why would I change prices?
**A:** To make the server more fun! Cheap food means players can eat more. Expensive armor means players have to work harder to get protection.

### Q: What if I ban something important?
**A:** You can always unban it with `/vt unbanitem <item>`. Nothing is gone forever!

### Q: Do villagers get mad when I change prices?
**A:** Nope! They don't know the difference. They just keep trading happily!

### Q: Can I change ALL prices?
**A:** Yes! Every single trade from every villager can be changed. There are 13 different jobs and hundreds of trades!

### Q: What if I forget what I changed?
**A:** Use `/vt status` to see all your changes. Or ask the server owner to check the files.

### Q: Is this cheating?
**A:** No way! This is just changing how the store works. Players still have to mine, farm, and explore to get emeralds.

## Commands Quick Reference 📝

### Basic Commands:
- `/vt on` - Turn on the plugin
- `/vt off` - Turn off the plugin
- `/vt status` - See all settings

### Price Commands:
- `/vt setprice <job> <item> <cost>` - Change price
- `/vt resetprice <job> <item>` - Reset to normal price
- `/vt listtrades <job>` - See what a job sells

### Ban Commands:
- `/vt banitem <item>` - Stop selling an item
- `/vt unbanitem <item>` - Allow selling again
- `/vt listbanneditems` - See banned items

### Restock Commands:
- `/vt instantrestock on` - Fast restock
- `/vt instantrestock off` - Normal restock

### Spy Commands:
- `/vt inspectvillager` - Look at villager's trades
- `/vt analyzetrades` - See trading statistics

## Having Problems? 😟

### "Command not found!"
- Make sure the plugin is installed and the server restarted
- Check if you have permission (ask server owner)

### "Invalid profession!"
- Use these jobs: armorer, butcher, cartographer, cleric, farmer, fisherman, fletcher, leatherworker, librarian, mason, shepherd, toolsmith, weaponsmith

### "Invalid item!"
- Use Minecraft item names like: diamond_sword, bread, fishing_rod
- Check spelling carefully!

### Plugin not working?
- Type `/vt status` to see if it's turned on
- Ask server owner to check the server console for errors

## Fun Facts! 🎈

1. **Villagers have 5 levels:** Novice, Apprentice, Journeyman, Expert, Master
2. **Each level sells better items** but wants more emeralds
3. **There are 13 different villager jobs** in Minecraft
4. **This plugin works on big servers** with hundreds of players
5. **You can change prices for ANY trade** - even enchanted books!

## Thanks for Reading! 🙏

Now you know how to control villager trading! Make your Minecraft server exactly how you want it. Remember to have fun and be fair to other players!

**Questions?** Ask the server owner or check `/vt status` to see what's happening.

---

*Made with ❤️ for Minecraft kids everywhere!*
