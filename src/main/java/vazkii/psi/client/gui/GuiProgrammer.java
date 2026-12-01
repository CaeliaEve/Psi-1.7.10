package vazkii.psi.client.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.angelica.glsm.GLStateManager;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.client.programmer.ProgrammerClientSession;
import vazkii.psi.client.programmer.ProgrammerClientSession.State;
import vazkii.psi.client.programmer.ProgrammerNumberInput;
import vazkii.psi.client.programmer.ProgrammerPieceCatalog;
import vazkii.psi.client.render.spell.SpellPieceRenderer;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.core.handler.PsiConfig;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.legacy.spell.SpellGridTransforms;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellParameter.Side;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Native legacy editor. The captured coordinates are labels; the session owns all authority. */
public final class GuiProgrammer extends GuiScreen {

    private static final ResourceLocation TEXTURE = new ResourceLocation("psi:textures/gui/programmer.png");
    private static final int EXPORT = 1;
    private static final int IMPORT = 2;
    private static final int PREVIOUS = 3;
    private static final int NEXT = 4;
    private final ProgrammerClientSession session;
    private final ProgrammerPieceCatalog catalog;
    private final ProgrammerPiecePanel panel;
    private final SpellCompiler compiler = new SpellCompiler(BasicSpellPieces.registry());
    private final String blockPosition;
    private State state = State.WAITING;
    private GuiTextField nameField;
    private GuiTextField commentField;
    private GuiTextField searchField;
    private int left;
    private int top;
    private int gridLeft;
    private int gridTop;
    private int selectedX;
    private int selectedY;
    private int panelX;
    private int panelY;
    private boolean panelOpen;
    private boolean commentOpen;
    private boolean repeatEnabled;
    private boolean draftInitialized;
    private PieceDocument clipboard;
    private SpellMetadata metadata;
    private SpellCompilationException error;
    private String feedback = "";

    public GuiProgrammer(ProgrammerClientSession session, ProgrammerPieceCatalog catalog, int x, int y, int z) {
        this(session, catalog, x + ", " + y + ", " + z);
    }

    public GuiProgrammer(ProgrammerClientSession session, ProgrammerPieceCatalog catalog) {
        this(session, catalog, null);
    }

    private GuiProgrammer(ProgrammerClientSession session, ProgrammerPieceCatalog catalog, String blockPosition) {
        this.session = session;
        this.catalog = catalog;
        this.blockPosition = blockPosition;
        panel = new ProgrammerPiecePanel(catalog, key -> I18n.format(key));
    }

    @Override
    public void initGui() {
        String oldComment = commentField == null ? "" : commentField.getText();
        String oldSearch = searchField == null ? "" : searchField.getText();
        boolean nameFocus = nameField != null && nameField.isFocused();
        left = (width - 174) / 2;
        top = (height - 184) / 2;
        gridLeft = left + 7;
        gridTop = top + 7;
        nameField = new GuiTextField(fontRendererObj, left + 44, top + 170, 120, 10);
        nameField.setMaxStringLength(20);
        nameField.setEnableBackgroundDrawing(false);
        nameField.setFocused(nameFocus);
        commentField = new GuiTextField(fontRendererObj, left, top + 82, 174, 20);
        commentField.setMaxStringLength(500);
        commentField.setText(oldComment);
        commentField.setVisible(commentOpen);
        commentField.setFocused(commentOpen);
        positionPanel();
        searchField = new GuiTextField(fontRendererObj, panelX + 18, panelY + 4, 70, 10);
        searchField.setMaxStringLength(500);
        searchField.setEnableBackgroundDrawing(false);
        searchField.setText(oldSearch);
        searchField.setVisible(panelOpen);
        searchField.setFocused(panelOpen);
        if (!repeatEnabled) {
            Keyboard.enableRepeatEvents(true);
            repeatEnabled = true;
        }
        refreshSession();
        refreshDraftFieldsAndCompile();
        rebuildButtons();
    }

    private boolean refreshSession() {
        Minecraft now = Minecraft.getMinecraft();
        State previous = state;
        state = session.refresh(
            now.getNetHandler() == null ? null
                : now.getNetHandler()
                    .getNetworkManager(),
            now.theWorld,
            now.thePlayer);
        if (state == State.INVALID) {
            if (now.currentScreen == this) now.displayGuiScreen(null);
            return false;
        }
        if (nameField != null) {
            nameField.setEnabled(state == State.EDITABLE && !commentOpen && !panelOpen);
            commentField.setEnabled(state == State.EDITABLE);
            searchField.setEnabled(state != State.WAITING && panelOpen);
            if (!draftInitialized && session.document() != null) refreshDraftFieldsAndCompile();
            if (previous != state) rebuildButtons();
        }
        return state != State.WAITING;
    }

    private boolean replace(SpellDocument next) {
        Minecraft now = Minecraft.getMinecraft();
        if (now.getNetHandler() == null) {
            refreshSession();
            return false;
        }
        boolean changed = session.replace(
            now.getNetHandler()
                .getNetworkManager(),
            now.theWorld,
            now.thePlayer,
            next);
        if (changed) afterChange();
        else refreshSession();
        return changed;
    }

    private void afterChange() {
        refreshDraftFieldsAndCompile();
        sendUpdate();
        refreshSession();
    }

    private void sendUpdate() {
        Minecraft now = Minecraft.getMinecraft();
        if (now.getNetHandler() == null || PsiNetwork.channel() == null) return;
        IMessage message = session.updateMessage(
            now.getNetHandler()
                .getNetworkManager(),
            now.theWorld,
            now.thePlayer);
        if (message != null) PsiNetwork.channel()
            .sendToServer(message);
    }

    private void refreshDraftFieldsAndCompile() {
        SpellDocument draft = session.document();
        if (draft == null) return;
        draftInitialized = true;
        if (nameField != null && !nameField.getText()
            .equals(draft.name())) nameField.setText(draft.name());
        metadata = null;
        error = null;
        try {
            metadata = compiler.compile(draft)
                .metadata();
        } catch (SpellCompilationException failure) {
            error = failure;
        }
        rebuildButtons();
    }

    @Override
    public void updateScreen() {
        refreshSession();
        if (nameField != null) {
            nameField.updateCursorCounter();
            commentField.updateCursorCounter();
            searchField.updateCursorCounter();
        }
    }

    @Override
    public void onGuiClosed() {
        if (repeatEnabled) {
            Keyboard.enableRepeatEvents(false);
            repeatEnabled = false;
        }
        if (session.isFlashRing()) sendUpdate();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return PsiConfig.pauseGameInProgrammer();
    }

    private PieceDocument selectedPiece() {
        SpellDocument draft = session.document();
        return draft == null ? null : draft.get(selectedX, selectedY);
    }

    private ProgrammerPieceCatalog.Entry entry(PieceDocument piece) {
        return piece == null ? null : catalog.byId(PieceRegistry.id(piece));
    }

    private void rebuildButtons() {
        if (nameField == null) return;
        buttonList.clear();
        boolean ready = state != State.WAITING && state != State.INVALID;
        boolean edit = state == State.EDITABLE;
        GuiButton export = new GuiButton(EXPORT, left + 176, top + (edit ? 152 : 168), 16, 14, ">");
        export.enabled = ready && !panelOpen && !commentOpen;
        buttonList.add(export);
        GuiButton importing = new GuiButton(IMPORT, left + 176, top + 168, 16, 14, "<");
        importing.visible = edit;
        importing.enabled = edit && !panelOpen && !commentOpen;
        buttonList.add(importing);
        GuiButton previous = new GuiButton(PREVIOUS, panelX + 4, panelY + 111, 16, 12, "<");
        previous.visible = panelOpen;
        previous.enabled = panelOpen && panel.page() > 0;
        buttonList.add(previous);
        GuiButton next = new GuiButton(NEXT, panelX + 80, panelY + 111, 16, 12, ">");
        next.visible = panelOpen;
        next.enabled = panelOpen && panel.page() + 1 < panel.pageCount();
        buttonList.add(next);
        PieceDocument piece = selectedPiece();
        ProgrammerPieceCatalog.Entry entry = entry(piece);
        if (entry == null || !ready || panelOpen || commentOpen) return;
        int id = 20;
        for (int index = 0; index < entry.parameters()
            .size(); index++) {
            ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                .get(index);
            for (Side side : Side.values()) {
                if (side == Side.OFF && !parameter.semantics()
                    .canDisable()) continue;
                int color = parameter.semantics()
                    .side(piece) == side ? parameter.color() : 0xFFFFFF;
                ProgrammerSideButton button = new ProgrammerSideButton(
                    id++,
                    left - 17 + side.offx * 8,
                    top + 70 + index * 26 + side.offy * 8,
                    index,
                    side,
                    color);
                button.enabled = edit;
                buttonList.add(button);
            }
        }
    }

    private void setParameter(int index, Side side, boolean toggle) {
        if (!refreshSession() || state != State.EDITABLE) return;
        PieceDocument piece = selectedPiece();
        ProgrammerPieceCatalog.Entry entry = entry(piece);
        if (entry == null || index < 0
            || index >= entry.parameters()
                .size())
            return;
        SpellParameter semantics = entry.parameters()
            .get(index)
            .semantics();
        if (toggle && semantics.side(piece) == side && semantics.canDisable()) side = Side.OFF;
        if (side == Side.OFF && !semantics.canDisable()) return;
        SpellDocument next = session.document();
        next.put(selectedX, selectedY, entry.withParameter(piece, index, side));
        replace(next);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!refreshSession()) return;
        if (button instanceof ProgrammerSideButton) {
            ProgrammerSideButton side = (ProgrammerSideButton) button;
            setParameter(side.parameterIndex, side.side, false);
        } else if (button.id == PREVIOUS || button.id == NEXT) {
            panel.turnPage(button.id == PREVIOUS ? -1 : 1);
            rebuildButtons();
        } else if (button.id == EXPORT && isShiftKeyDown()) {
            setClipboardString(
                SpellDocumentCodec.write(session.document())
                    .toString());
        } else if (button.id == IMPORT && state == State.EDITABLE && isShiftKeyDown()) {
            importClipboard();
        }
    }

    private void importClipboard() {
        if (!refreshSession() || state != State.EDITABLE) return;
        try {
            String text = getClipboardString();
            NBTBase parsed;
            try {
                parsed = JsonToNBT.func_150315_a(text);
            } catch (NBTException syntax) {
                parsed = JsonToNBT.func_150315_a(text.replaceAll("([^a-z0-9])\\d+:", "$1"));
            }
            if (!(parsed instanceof NBTTagCompound)) throw new IllegalArgumentException("root must be a compound");
            NBTTagCompound root = (NBTTagCompound) parsed;
            SpellDocument imported = SpellDocumentCodec.read(root);
            if (imported == null) throw new IllegalArgumentException("validSpell is missing or false");
            imported = SpellDocumentCodec.read(SpellDocumentCodec.write(imported));
            if (replace(imported)) {
                feedback = "";
                NBTTagList mods = root.getTagList("modsRequired", 10);
                for (int i = 0; i < mods.tagCount(); i++) {
                    String mod = mods.getCompoundTagAt(i)
                        .getString("modName");
                    if (!Loader.isModLoaded(mod)) notifyUser(I18n.format("psimisc.modnotfound", mod));
                }
                // Source modern versions have no defined ordering against this legacy port.
                notifyUser(I18n.format("psimisc.spellmaynotfunctionasintended"));
            }
        } catch (NBTException | IllegalArgumentException failure) {
            feedback = I18n.format("psimisc.malformed_json", failure.getMessage());
        }
    }

    private void notifyUser(String text) {
        Minecraft now = Minecraft.getMinecraft();
        if (now.thePlayer != null) now.thePlayer.addChatMessage(new ChatComponentText(text));
    }

    @Override
    protected void keyTyped(char character, int key) {
        boolean ready = refreshSession();
        if (state == State.INVALID) return;
        if (commentOpen
            && (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER || key == Keyboard.KEY_ESCAPE)) {
            closeComment(key != Keyboard.KEY_ESCAPE);
            return;
        }
        GuiTextField field = commentOpen ? commentField
            : searchField.isFocused() ? searchField : nameField.isFocused() ? nameField : null;
        if (field != null) {
            String before = field.getText();
            boolean consumed = field.textboxKeyTyped(character, key);
            if (!before.equals(field.getText())) {
                if (field == searchField) {
                    panel.search(field.getText());
                    rebuildButtons();
                } else if (field == nameField && state == State.EDITABLE) {
                    replace(
                        session.document()
                            .withName(field.getText()));
                }
            }
            if (consumed) return;
            if (field == nameField && key == Keyboard.KEY_TAB) {
                nameField.setFocused(false);
                return;
            }
            if (key != Keyboard.KEY_RETURN && key != Keyboard.KEY_NUMPADENTER
                && key != Keyboard.KEY_ESCAPE
                && !(panelOpen && (key == Keyboard.KEY_TAB || key == Keyboard.KEY_PRIOR || key == Keyboard.KEY_NEXT)))
                return;
        }
        if (panelOpen) {
            if (key == Keyboard.KEY_ESCAPE) closePanel();
            else if (key == Keyboard.KEY_TAB) panel.moveCursor(altDown() ? -1 : 1);
            else if (key == Keyboard.KEY_PRIOR || key == Keyboard.KEY_NEXT) {
                panel.turnPage(key == Keyboard.KEY_PRIOR ? -1 : 1);
                rebuildButtons();
            } else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) choose(panel.selected());
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) {
            if (mc.currentScreen == this) mc.displayGuiScreen(null);
            return;
        }
        if (!ready) return;
        PieceDocument piece = selectedPiece();
        ProgrammerPieceCatalog.Entry entry = entry(piece);
        boolean ctrl = isCtrlKeyDown();
        if (state == State.EDITABLE && !ctrl && !altDown() && entry != null && entry.numberInput()) {
            String before = piece.data()
                .getString("constantValue");
            String next = key == Keyboard.KEY_BACK ? ProgrammerNumberInput.backspace(before)
                : ProgrammerNumberInput.type(before, character);
            if (!next.equals(before)) {
                changePieceText("constantValue", next);
                return;
            }
        }
        if (key == Keyboard.KEY_TAB) {
            nameField.setFocused(true);
            return;
        }
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            openPanel();
            return;
        }
        if (ctrl && key == Keyboard.KEY_C) {
            clipboard = piece;
            return;
        }
        if (ctrl && key == Keyboard.KEY_D && piece != null) {
            openComment();
            return;
        }
        Side direction = key == Keyboard.KEY_UP ? Side.TOP
            : key == Keyboard.KEY_DOWN ? Side.BOTTOM
                : key == Keyboard.KEY_LEFT ? Side.LEFT : key == Keyboard.KEY_RIGHT ? Side.RIGHT : null;
        if (direction != null) {
            arrow(direction, ctrl);
            return;
        }
        if (state != State.EDITABLE) return;
        if (ctrl && (key == Keyboard.KEY_Z || key == Keyboard.KEY_Y)) {
            Minecraft now = Minecraft.getMinecraft();
            if (now.getNetHandler() == null) {
                refreshSession();
                return;
            }
            boolean changed = key == Keyboard.KEY_Z ? session.undo(
                now.getNetHandler()
                    .getNetworkManager(),
                now.theWorld,
                now.thePlayer)
                : session.redo(
                    now.getNetHandler()
                        .getNetworkManager(),
                    now.theWorld,
                    now.thePlayer);
            if (changed) afterChange();
            else refreshSession();
        } else if (ctrl && key == Keyboard.KEY_X) {
            clipboard = piece;
            put(null);
        } else if (ctrl && key == Keyboard.KEY_V && clipboard != null) {
            put(clipboard);
        } else if (key == Keyboard.KEY_DELETE || key == Keyboard.KEY_BACK) {
            if (ctrl && isShiftKeyDown()) {
                SpellDocument next = session.document()
                    .withName("");
                for (int gx = 0; gx < 9; gx++) for (int gy = 0; gy < 9; gy++) next.put(gx, gy, null);
                replace(next);
            } else put(null);
        }
    }

    private void arrow(Side side, boolean ctrl) {
        if (ctrl) {
            if (state != State.EDITABLE) return;
            SpellDocument next = session.document();
            if (isShiftKeyDown()) {
                if (side == Side.LEFT || side == Side.RIGHT) SpellGridTransforms.rotate(next, side == Side.RIGHT);
                else SpellGridTransforms.mirrorVertical(next);
                replace(next);
            } else if (SpellGridTransforms.shift(next, side.offx, side.offy, false)) {
                SpellGridTransforms.shift(next, side.offx, side.offy, true);
                replace(next);
            }
            return;
        }
        ProgrammerPieceCatalog.Entry entry = entry(selectedPiece());
        for (int index = 0; index < 4; index++) {
            if (Keyboard.isKeyDown(Keyboard.KEY_1 + index) && entry != null
                && index < entry.parameters()
                    .size()) {
                setParameter(index, side, true);
                return;
            }
        }
        int nx = selectedX + side.offx;
        int ny = selectedY + side.offy;
        if (!inGrid(nx, ny)) return;
        selectedX = nx;
        selectedY = ny;
        if (isShiftKeyDown() && state == State.EDITABLE && selectedPiece() == null) {
            ProgrammerPieceCatalog.Entry connector = catalog.byId("psi:connector");
            Side back = side == Side.TOP ? Side.BOTTOM
                : side == Side.BOTTOM ? Side.TOP : side == Side.LEFT ? Side.RIGHT : Side.LEFT;
            put(connector.withParameter(connector.newPiece(), 0, back));
        }
        rebuildButtons();
    }

    private void put(PieceDocument piece) {
        if (!refreshSession() || state != State.EDITABLE) return;
        SpellDocument next = session.document();
        next.put(selectedX, selectedY, piece);
        replace(next);
    }

    private void changePieceText(String key, String value) {
        if (!refreshSession() || state != State.EDITABLE) return;
        PieceDocument piece = selectedPiece();
        if (piece == null) return;
        NBTTagCompound data = piece.data();
        data.setString(key, value);
        put(piece.withData(data));
    }

    private void openComment() {
        commentOpen = true;
        commentField.setText(
            selectedPiece().data()
                .getString("comment"));
        commentField.setVisible(true);
        commentField.setFocused(true);
        nameField.setFocused(false);
        nameField.setEnabled(false);
        rebuildButtons();
    }

    private void closeComment(boolean commit) {
        String text = commentField.getText();
        commentOpen = false;
        commentField.setVisible(false);
        commentField.setFocused(false);
        if (commit) changePieceText("comment", text);
        refreshSession();
        rebuildButtons();
    }

    private void positionPanel() {
        panelX = Math.max(0, Math.min(Math.max(0, width - 100), gridLeft + (selectedX + 1) * 18));
        panelY = Math.max(0, Math.min(Math.max(0, height - 125), gridTop));
    }

    private void openPanel() {
        positionPanel();
        searchField.xPosition = panelX + 18;
        searchField.yPosition = panelY + 4;
        panel.search("");
        panelOpen = true;
        searchField.setText("");
        searchField.setVisible(true);
        searchField.setFocused(true);
        searchField.setEnabled(true);
        nameField.setFocused(false);
        nameField.setEnabled(false);
        rebuildButtons();
    }

    private void closePanel() {
        panelOpen = false;
        searchField.setVisible(false);
        searchField.setFocused(false);
        searchField.setEnabled(false);
        refreshSession();
        rebuildButtons();
    }

    private void choose(ProgrammerPiecePanel.Choice choice) {
        if (!refreshSession() || choice == null) return;
        if (state == State.EDITABLE) {
            SpellDocument next = session.document();
            next.put(selectedX, selectedY, choice.newPiece());
            if (next.name()
                .isEmpty()
                && choice.entry()
                    .kind() == PieceBehavior.Kind.TRICK) {
                Matcher matcher = Pattern.compile(I18n.format("psimisc.trick_pattern"))
                    .matcher(
                        I18n.format(
                            choice.entry()
                                .nameKey()));
                if (matcher.find() && matcher.groupCount() > 0) next = next.withName(matcher.group(1));
            }
            replace(next);
        }
        closePanel();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        boolean ready = refreshSession();
        if (!ready) return;
        if (panelOpen) {
            if (!inside(mouseX, mouseY, panelX, panelY, 100, 125)) {
                closePanel();
                return;
            }
            searchField.mouseClicked(mouseX, mouseY, button);
            int px = mouseX - panelX - 5;
            int py = mouseY - panelY - 20;
            if (button == 0 && px >= 0 && py >= 0 && px < 90 && py < 90) {
                choose(panel.selectVisible(px / 18 + py / 18 * 5));
            } else super.mouseClicked(mouseX, mouseY, button);
            return;
        }
        if (commentOpen) {
            commentField.mouseClicked(mouseX, mouseY, button);
            return;
        }
        nameField.mouseClicked(mouseX, mouseY, button);
        int gx = mouseX - gridLeft;
        int gy = mouseY - gridTop;
        if (gx >= 0 && gy >= 0 && gx < 162 && gy < 162 && (button == 0 || button == 1)) {
            selectedX = gx / 18;
            selectedY = gy / 18;
            nameField.setFocused(false);
            if (button == 1) {
                if (isShiftKeyDown()) put(null);
                else openPanel();
            }
            rebuildButtons();
        } else super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void handleMouseInput() {
        if (refreshSession() && panelOpen) {
            int wheel = Mouse.getEventDWheel();
            if (wheel != 0) {
                panel.turnPage(wheel > 0 ? -1 : 1);
                rebuildButtons();
            }
        }
        // Native dispatch also delivers button release and drag events.
        super.handleMouseInput();
    }

    private static boolean altDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
    }

    private static boolean inGrid(int gx, int gy) {
        return gx >= 0 && gy >= 0 && gx < 9 && gy < 9;
    }

    private static boolean inside(int mx, int my, int rx, int ry, int w, int h) {
        return mx >= rx && my >= ry && mx < rx + w && my < ry + h;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        refreshSession();
        if (state == State.INVALID) return;
        protectedDraw(() -> drawContents(mouseX, mouseY, partialTicks));
    }

    /** Native item and tooltip code mutates both GL state and two independent Java z levels. */
    private void protectedDraw(Runnable drawing) {
        int mode = GLStateManager.glGetInteger(GL11.GL_MATRIX_MODE);
        float guiZ = zLevel;
        float itemZ = itemRender.zLevel;
        GLStateManager.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_LIGHTING_BIT
                | GL11.GL_POLYGON_BIT);
        try {
            GLStateManager.glMatrixMode(GL11.GL_MODELVIEW);
            GLStateManager.glPushMatrix();
            try {
                drawing.run();
            } finally {
                GLStateManager.glMatrixMode(GL11.GL_MODELVIEW);
                GLStateManager.glPopMatrix();
            }
        } finally {
            zLevel = guiZ;
            itemRender.zLevel = itemZ;
            try {
                GLStateManager.glPopAttrib();
            } finally {
                GLStateManager.glMatrixMode(mode);
            }
        }
    }

    private void texture() {
        mc.getTextureManager()
            .bindTexture(TEXTURE);
        GLStateManager.glColor4f(1, 1, 1, 1);
    }

    private void drawContents(int mouseX, int mouseY, float partialTicks) {
        GLStateManager.glDisable(GL11.GL_LIGHTING);
        GLStateManager.glEnable(GL11.GL_TEXTURE_2D);
        drawDefaultBackground();
        texture();
        drawTexturedModalRect(left, top, 0, 0, 174, 184);
        SpellDocument draft = session.document();
        if (draft == null) {
            drawCenteredString(fontRendererObj, I18n.format("tile.psi.programmer.name"), left + 87, top - 12, 0xFFFFFF);
            drawCenteredString(
                fontRendererObj,
                I18n.format("psimisc.programmer_waiting"),
                width / 2,
                top + 80,
                0xFFFFFF);
            return;
        }
        GLStateManager.glPushMatrix();
        try {
            GLStateManager.glTranslatef(gridLeft, gridTop, 0);
            SpellPieceRenderer.draw(draft, catalog);
        } finally {
            GLStateManager.glPopMatrix();
        }
        texture();
        drawTexturedModalRect(gridLeft + selectedX * 18, gridTop + selectedY * 18, 32, 184, 16, 16);
        int hx = mouseX < gridLeft ? -1 : (mouseX - gridLeft) / 18;
        int hy = mouseY < gridTop ? -1 : (mouseY - gridTop) / 18;
        if (panelOpen || commentOpen || !inGrid(hx, hy)) hx = hy = -1;
        if (altDown() && !panelOpen && !commentOpen) {
            hx = selectedX;
            hy = selectedY;
        }
        List<String> commentTooltip = new ArrayList<>();
        if (inGrid(hx, hy)) {
            drawTexturedModalRect(gridLeft + hx * 18, gridTop + hy * 18, 16, 184, 16, 16);
        }
        if (error != null && inGrid(error.x(), error.y())) {
            drawString(fontRendererObj, "!!", gridLeft + error.x() * 18 + 12, gridTop + error.y() * 18 + 8, 0xFF0000);
        }
        drawString(fontRendererObj, I18n.format("psimisc.name"), left + 7, top + 171, 0xFFFFFF);
        String coords;
        if (PsiConfig.letterNumberGridCoordinates()) {
            coords = inGrid(hx, hy)
                ? I18n.format("psimisc.programmer_coords_letters", letter(selectedX), selectedY + 1, letter(hx), hy + 1)
                : I18n.format("psimisc.programmer_coords_no_cursor_letters", letter(selectedX), selectedY + 1);
        } else {
            coords = inGrid(hx, hy)
                ? I18n.format("psimisc.programmer_coords", selectedX + 1, selectedY + 1, hx + 1, hy + 1)
                : I18n.format("psimisc.programmer_coords_no_cursor", selectedX + 1, selectedY + 1);
        }
        drawString(fontRendererObj, coords, left + 4, top + 186, 0xBBBBBB);
        if (blockPosition != null) {
            drawCenteredString(fontRendererObj, blockPosition, left + 87, top + 199, 0x888888);
        }
        ProgrammerPieceCatalog.Entry selected = entry(selectedPiece());
        drawCenteredString(
            fontRendererObj,
            I18n.format(selected != null ? selected.nameKey()
                : session.isFlashRing() ? "item.psi.flash_ring.name" : "tile.psi.programmer.name"),
            left + 87,
            top - 12,
            0xFFFFFF);
        if (state == State.BROWSING) {
            drawCenteredString(fontRendererObj, I18n.format("psimisc.spectator"), left + 87, top - 24, 0xFF6666);
        }
        List<String> tooltip = new ArrayList<>();
        drawStatusAndCosts(mouseX, mouseY, tooltip);
        drawConfiguration();
        int helpY = top + (state == State.EDITABLE ? 136 : 152);
        texture();
        boolean helpHover = inside(mouseX, mouseY, left + 176, helpY, 12, 12);
        drawTexturedModalRect(left + 176, helpY, 174 + (helpHover ? 12 : 0), 193, 12, 12);
        if (helpHover && !panelOpen && !commentOpen) {
            tooltip.add(I18n.format("psimisc.programmer_help"));
            if (isShiftKeyDown()) {
                String ctrl = I18n.format(Minecraft.isRunningOnMac ? "psimisc.ctrl_mac" : "psimisc.ctrl_windows");
                for (int index = 0; index <= 22; index++) {
                    if (index != 14 && index != 15) tooltip.add(I18n.format("psi.programmer_reference" + index, ctrl));
                }
            } else tooltip.add(I18n.format("psimisc.shift_for_info"));
        }
        if (!panelOpen && !commentOpen
            && inside(mouseX, mouseY, left + 176, top + (state == State.EDITABLE ? 152 : 168), 16, 14)) {
            tooltip.add(I18n.format("psimisc.export_to_clipboard"));
            tooltip.add(I18n.format("psimisc.must_hold_shift"));
        }
        if (state == State.EDITABLE && !panelOpen
            && !commentOpen
            && inside(mouseX, mouseY, left + 176, top + 168, 16, 14)) {
            tooltip.add(I18n.format("psimisc.import_from_clipboard"));
            tooltip.add(I18n.format("psimisc.must_hold_shift"));
        }
        nameField.drawTextBox();
        if (panelOpen) drawPanel(mouseX, mouseY, tooltip);
        if (commentOpen) {
            commentField.drawTextBox();
            drawCenteredString(fontRendererObj, I18n.format("psimisc.enter_commit"), left + 87, top + 106, 0xFFFFFF);
            drawCenteredString(fontRendererObj, I18n.format("psimisc.semicolon_line"), left + 87, top + 116, 0xFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (!feedback.isEmpty()) drawCenteredString(fontRendererObj, feedback, width / 2, top + 212, 0xFF6666);
        if (inGrid(hx, hy)) {
            PieceDocument piece = draft.get(hx, hy);
            if (piece != null) {
                pieceTooltip(piece, tooltip);
                String comment = piece.data()
                    .getString("comment");
                if (!comment.isEmpty()) commentTooltip.addAll(Arrays.asList(comment.split(";", -1)));
            }
        }
        final int tx = altDown() && inGrid(hx, hy) ? gridLeft + hx * 18 + 10 : mouseX;
        final int ty = altDown() && inGrid(hx, hy) ? gridTop + hy * 18 + 8 : mouseY;
        if (!tooltip.isEmpty()) protectedDraw(() -> drawHoveringText(tooltip, tx, ty, fontRendererObj));
        if (!commentTooltip.isEmpty()) {
            protectedDraw(
                () -> drawHoveringText(commentTooltip, tx, ty - 9 - commentTooltip.size() * 10, fontRendererObj));
        }
        if (!panelOpen && !commentOpen && inside(mouseX, mouseY, left - 42, top + 12, 16, 16)) {
            ItemStack cad = PsiAPI.getPlayerCAD(mc.thePlayer);
            if (cad != null) protectedDraw(() -> renderToolTip(cad, mouseX, mouseY));
        }
    }

    private void drawConfiguration() {
        if (panelOpen || commentOpen) return;
        ProgrammerPieceCatalog.Entry entry = entry(selectedPiece());
        if (entry == null || entry.parameters()
            .isEmpty()) return;
        texture();
        drawTexturedModalRect(left - 81, top + 55, 174, 30, 81, 115);
        drawString(fontRendererObj, I18n.format("psimisc.config"), left - 76, top + 59, 0xFFFFFF);
        for (int index = 0; index < entry.parameters()
            .size(); index++) {
            String text = I18n.format(
                entry.parameters()
                    .get(index)
                    .semantics()
                    .name());
            fontRendererObj.drawSplitString(text, left - 76, top + 78 + index * 26, 48, 0xFFFFFF);
        }
    }

    private void drawPanel(int mouseX, int mouseY, List<String> tooltip) {
        drawRect(panelX, panelY, panelX + 100, panelY + 125, 0xF0222222);
        List<ProgrammerPiecePanel.Choice> visible = panel.visible();
        for (int index = 0; index < visible.size(); index++) {
            int px = panelX + 5 + index % 5 * 18;
            int py = panelY + 20 + index / 5 * 18;
            if (index == panel.cursor()) drawRect(px - 1, py - 1, px + 17, py + 17, 0xFF777777);
            SpellDocument preview = new SpellDocument("", new UUID(0, 0));
            preview.put(
                0,
                0,
                visible.get(index)
                    .newPiece());
            GLStateManager.glPushMatrix();
            try {
                GLStateManager.glTranslatef(px, py, 1);
                SpellPieceRenderer.drawPiece(preview, 0, 0, catalog, false);
            } finally {
                GLStateManager.glPopMatrix();
            }
            if (inside(mouseX, mouseY, px, py, 18, 18)) pieceTooltip(preview.get(0, 0), tooltip);
        }
        searchField.drawTextBox();
        drawCenteredString(
            fontRendererObj,
            panel.pageCount() == 0 ? "0/0" : (panel.page() + 1) + "/" + panel.pageCount(),
            panelX + 50,
            panelY + 113,
            0xFFFFFF);
        if (inside(mouseX, mouseY, panelX + 4, panelY + 111, 16, 12)) tooltip.add(I18n.format("psimisc.prev_page"));
        if (inside(mouseX, mouseY, panelX + 80, panelY + 111, 16, 12)) tooltip.add(I18n.format("psimisc.next_page"));
    }

    private void pieceTooltip(PieceDocument piece, List<String> tooltip) {
        ProgrammerPieceCatalog.Entry entry = entry(piece);
        if (entry == null) {
            tooltip.add(I18n.format("psimisc.unsupported_piece", PieceRegistry.id(piece)));
            return;
        }
        tooltip.add(I18n.format(entry.nameKey()));
        tooltip.addAll(fontRendererObj.listFormattedStringToWidth(I18n.format(entry.descriptionKey()), 220));
        if (isShiftKeyDown()) {
            for (ProgrammerPieceCatalog.Parameter parameter : entry.parameters()) {
                SpellParameter semantics = parameter.semantics();
                tooltip.add(
                    I18n.format(semantics.name()) + ": "
                        + I18n.format(ProgrammerPiecePanel.inputTypeKey(semantics))
                        + (semantics.requiresConstant() ? " (" + I18n.format("psimisc.constant") + ")" : ""));
            }
            tooltip.add(I18n.format(entry.evaluationTypeKey()));
        } else tooltip.add(I18n.format("psimisc.shift_for_info"));
    }

    private void drawStatusAndCosts(int mouseX, int mouseY, List<String> tooltip) {
        texture();
        drawTexturedModalRect(left - 48, top + 5, 174, 0, 48, 30);
        drawTexturedModalRect(left - 16, top + 13, error == null ? 0 : 12, 212, 12, 12);
        if (!panelOpen && !commentOpen && inside(mouseX, mouseY, left - 16, top + 13, 12, 12)) {
            tooltip.add(I18n.format(error == null ? "psimisc.compiled" : "psimisc.errored"));
            if (error != null) {
                String key = error.getMessage();
                ProgrammerPieceCatalog.Entry bad = inGrid(error.x(), error.y()) ? entry(
                    session.document()
                        .get(error.x(), error.y()))
                    : null;
                tooltip.add(I18n.format(key, bad == null ? "?" : I18n.format(bad.nameKey())));
                if (inGrid(error.x(), error.y())) tooltip.add("[" + letter(error.x()) + ", " + (error.y() + 1) + "]");
            }
        }
        ItemStack cad = PsiAPI.getPlayerCAD(mc.thePlayer);
        if (cad != null) {
            protectedDraw(() -> {
                RenderHelper.enableGUIStandardItemLighting();
                itemRender
                    .renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), cad, left - 42, top + 12);
            });
        }
        if (metadata == null) return;
        for (EnumSpellStat stat : EnumSpellStat.values()) {
            int value = metadata.getStat(stat);
            int limit = stat.getTarget() == null ? -1
                : cad != null && cad.getItem() instanceof ICAD
                    ? ((ICAD) cad.getItem()).getStatValue(cad, stat.getTarget())
                    : 0;
            String text = stat == EnumSpellStat.COST
                ? value + " (" + Math.max(0, ItemCAD.getRealCost(cad, null, value)) + ")"
                : value + "/" + (limit == -1 ? "\u221e" : limit);
            int sy = top + 20 + stat.ordinal() * 20;
            texture();
            drawTexturedModalRect(left + 177, sy, (stat.ordinal() + 1) * 12, 200, 12, 12);
            drawString(fontRendererObj, text, left + 193, sy + 2, limit != -1 && limit < value ? 0xFF6666 : 0xFFFFFF);
            if (!panelOpen && !commentOpen && inside(mouseX, mouseY, left + 177, sy, 12, 12)) {
                tooltip.add(I18n.format(stat.getName()));
                tooltip.add(I18n.format(stat.getDesc()));
            }
        }
    }

    private static String letter(int gx) {
        return Character.toString((char) ('A' + gx));
    }
}
