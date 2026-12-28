package com.huanchengfly.tieba.post.ui.page.chat

import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.utils.BlockAddResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatListActionsTest {
    private fun newController(accountUid: String = "100"): ChatListActionController =
        ChatListActionController().apply { onAccountChanged(accountUid) }

    @Test
    fun onlyLoggedInNonSelfSessionsAreActionable() {
        assertTrue(ChatActionTarget("100", 200L).isActionable)
        assertFalse(ChatActionTarget("", 200L).isActionable)
        assertFalse(ChatActionTarget("100", 100L).isActionable)
        assertFalse(ChatActionTarget("100", 0L).isActionable)
        assertFalse(ChatActionTarget("100", -5L).isActionable)

        val controller = newController()
        assertNull(controller.beginPermissionQuery(100L))
        assertNull(controller.beginPermissionQuery(0L))
        assertNull(controller.beginLocalBlock(100L))
    }

    @Test
    fun queryResultOpensDialogWithQueriedPermissions() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)
        assertNotNull(request)

        val queried = PermissionListBean(follow = 1, interact = 0, chat = 1)
        assertTrue(controller.completePermissionQuery(request!!, queried))

        val dialog = controller.state.permissionDialog
        assertNotNull(dialog)
        assertEquals(ChatActionTarget("100", 200L), dialog!!.target)
        assertEquals(request.id, dialog.requestId)
        assertEquals(1, dialog.permissions.follow)
        assertEquals(0, dialog.permissions.interact)
        assertEquals(1, dialog.permissions.chat)
        assertNull(controller.state.pendingPermissionQuery)
    }

    @Test
    fun queryFailureKeepsDialogClosedAndReturnsMessage() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!

        assertEquals(R.string.chat_action_block_query_failed, controller.failPermissionQuery(request))
        assertNull(controller.state.permissionDialog)
        assertNull(controller.failPermissionQuery(request))
    }

    @Test
    fun queryResultIsIgnoredAfterAccountSwitch() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!

        controller.onAccountChanged("101")

        assertFalse(controller.completePermissionQuery(request, PermissionListBean(1, 1, 1)))
        assertNull(controller.state.permissionDialog)
        assertNull(controller.failPermissionQuery(request))
    }

    @Test
    fun queryResultIsIgnoredAfterSelectingAnotherSession() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!

        controller.onSessionSelected(201L)

        assertFalse(controller.completePermissionQuery(request, PermissionListBean(1, 1, 1)))
        assertNull(controller.state.permissionDialog)
    }

    @Test
    fun selectingSameSessionKeepsPendingQuery() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!

        controller.onSessionSelected(200L)

        assertTrue(controller.completePermissionQuery(request, PermissionListBean(1, 0, 0)))
        assertEquals(200L, controller.state.permissionDialog!!.target.peerUid)
    }

    @Test
    fun anOlderQueryCannotOverrideANewerQuery() {
        val controller = newController()
        val first = controller.beginPermissionQuery(200L)!!
        val second = controller.beginPermissionQuery(201L)!!

        assertFalse(controller.completePermissionQuery(first, PermissionListBean(1, 1, 1)))
        assertTrue(controller.completePermissionQuery(second, PermissionListBean(0, 0, 1)))
        assertEquals(201L, controller.state.permissionDialog!!.target.peerUid)
    }

    @Test
    fun confirmSubmitsEditedPermissionsForTheDialogTarget() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!
        controller.completePermissionQuery(request, PermissionListBean(1, 0, 1))

        val submit = controller.confirmPermission(request.id, PermissionListBean(0, 1, 1))

        assertNotNull(submit)
        assertEquals(ChatActionTarget("100", 200L), submit!!.request.target)
        assertEquals(0, submit.permissions.follow)
        assertEquals(1, submit.permissions.interact)
        assertEquals(1, submit.permissions.chat)
        assertNull(controller.state.permissionDialog)
    }

    @Test
    fun dismissingDialogDiscardsPendingConfirmation() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!
        controller.completePermissionQuery(request, PermissionListBean(1, 0, 1))

        controller.dismissPermissionDialog(request.id)

        assertNull(controller.state.permissionDialog)
        assertNull(controller.confirmPermission(request.id, PermissionListBean(0, 1, 1)))
    }

    @Test
    fun dismissAfterConfirmDoesNotDropInFlightSubmitResult() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!
        controller.completePermissionQuery(request, PermissionListBean(1, 0, 1))
        val submit = controller.confirmPermission(request.id, PermissionListBean(0, 1, 1))!!

        controller.dismissPermissionDialog(request.id)

        assertEquals(R.string.chat_action_block_submit_success, controller.completePermissionSubmit(submit, true))
    }

    @Test
    fun submitFailureReturnsFailureMessageOnlyOnce() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!
        controller.completePermissionQuery(request, PermissionListBean(0, 0, 0))
        val submit = controller.confirmPermission(request.id, PermissionListBean(1, 1, 1))!!

        assertEquals(R.string.chat_action_block_submit_failed, controller.completePermissionSubmit(submit, false))
        assertNull(controller.completePermissionSubmit(submit, true))
    }

    @Test
    fun confirmIsIgnoredAfterAccountSwitch() {
        val controller = newController()
        val request = controller.beginPermissionQuery(200L)!!
        controller.completePermissionQuery(request, PermissionListBean(1, 0, 1))

        controller.onAccountChanged("101")

        assertNull(controller.state.permissionDialog)
        assertNull(controller.confirmPermission(request.id, PermissionListBean(1, 1, 1)))
    }

    @Test
    fun staleSubmitResultIsIgnoredAfterAccountSwitchOrSessionChange() {
        val controller = newController()
        val firstRequest = controller.beginPermissionQuery(200L)!!
        controller.completePermissionQuery(firstRequest, PermissionListBean(1, 0, 1))
        val firstSubmit = controller.confirmPermission(firstRequest.id, PermissionListBean(1, 1, 1))!!

        controller.onAccountChanged("101")
        assertNull(controller.completePermissionSubmit(firstSubmit, true))

        controller.onAccountChanged("100")
        val secondRequest = controller.beginPermissionQuery(200L)!!
        controller.completePermissionQuery(secondRequest, PermissionListBean(1, 0, 1))
        val secondSubmit = controller.confirmPermission(secondRequest.id, PermissionListBean(1, 1, 1))!!

        controller.onSessionSelected(201L)
        assertNull(controller.completePermissionSubmit(secondSubmit, false))
    }

    @Test
    fun localBlockResultsMapToDistinctMessages() {
        assertEquals(R.string.chat_action_local_block_added, localBlockResultMessage(BlockAddResult.Added))
        assertEquals(R.string.chat_action_local_block_exists, localBlockResultMessage(BlockAddResult.AlreadyExists))
        assertEquals(R.string.chat_action_local_block_failed, localBlockResultMessage(BlockAddResult.Failed))
    }

    @Test
    fun localBlockResultIsIgnoredAfterSessionChangeOrAccountSwitch() {
        val controller = newController()
        val first = controller.beginLocalBlock(200L)!!
        controller.onSessionSelected(201L)
        assertNull(controller.completeLocalBlock(first, BlockAddResult.Added))

        val second = controller.beginLocalBlock(200L)!!
        controller.onAccountChanged("101")
        assertNull(controller.completeLocalBlock(second, BlockAddResult.Added))
    }

    @Test
    fun newerLocalBlockReplacesOlderRequest() {
        val controller = newController()
        val first = controller.beginLocalBlock(200L)!!
        val second = controller.beginLocalBlock(201L)!!

        assertNull(controller.completeLocalBlock(first, BlockAddResult.Added))
        assertEquals(
            R.string.chat_action_local_block_added,
            controller.completeLocalBlock(second, BlockAddResult.Added),
        )
        assertNull(controller.completeLocalBlock(second, BlockAddResult.Added))
    }
}
