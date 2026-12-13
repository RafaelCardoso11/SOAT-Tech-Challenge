# O Learner Lab não permite criar papéis IAM e gera os do EKS com prefixo e sufixo que variam por conta.
data "aws_iam_roles" "cluster" {
  name_regex = "LabEksClusterRole"
}

data "aws_iam_roles" "node" {
  name_regex = "LabEksNodeRole"
}

locals {
  cluster_role_arn = one(data.aws_iam_roles.cluster.arns)
  # O Readme do lab cita o papel do cluster também para os nós; o dos nós só é usado se existir.
  node_role_arn = coalesce(one(data.aws_iam_roles.node.arns), local.cluster_role_arn)
}

resource "aws_eks_cluster" "this" {
  name     = var.project
  version  = var.kubernetes_version
  role_arn = local.cluster_role_arn

  vpc_config {
    subnet_ids             = aws_subnet.public[*].id
    endpoint_public_access = true
  }

  access_config {
    authentication_mode                         = "API_AND_CONFIG_MAP"
    bootstrap_cluster_creator_admin_permissions = true
  }
}

resource "aws_eks_node_group" "this" {
  cluster_name    = aws_eks_cluster.this.name
  node_group_name = "${var.project}-nodes"
  node_role_arn   = local.node_role_arn
  subnet_ids      = aws_subnet.public[*].id
  instance_types  = [var.node_instance_type]

  scaling_config {
    desired_size = var.node_desired_size
    min_size     = var.node_min_size
    max_size     = var.node_max_size
  }

  lifecycle {
    ignore_changes = [scaling_config[0].desired_size]
  }
}

resource "aws_eks_addon" "metrics_server" {
  cluster_name = aws_eks_cluster.this.name
  addon_name   = "metrics-server"

  depends_on = [aws_eks_node_group.this]
}
