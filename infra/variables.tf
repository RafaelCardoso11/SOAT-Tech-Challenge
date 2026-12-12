variable "region" {
  description = "Região AWS (o Learner Lab só libera us-east-1 e us-west-2)."
  type        = string
  default     = "us-east-1"
}

variable "project" {
  description = "Prefixo dos nomes dos recursos."
  type        = string
  default     = "oficina"
}

variable "cluster_role_name" {
  description = "Papel IAM pré-criado no Learner Lab usado pelo control plane do EKS."
  type        = string
  default     = "LabRole"
}

variable "node_role_name" {
  description = "Papel IAM pré-criado no Learner Lab usado pelos nós do EKS."
  type        = string
  default     = "LabRole"
}

variable "kubernetes_version" {
  description = "Versão do Kubernetes do EKS; null usa a versão padrão da AWS."
  type        = string
  default     = null
}

variable "node_instance_type" {
  description = "Tipo de instância dos nós (o Learner Lab aceita de nano a large)."
  type        = string
  default     = "t3.medium"
}

variable "node_desired_size" {
  type    = number
  default = 2
}

variable "node_min_size" {
  type    = number
  default = 1
}

variable "node_max_size" {
  type    = number
  default = 3
}

variable "db_instance_class" {
  type    = string
  default = "db.t3.micro"
}

variable "db_storage_type" {
  type    = string
  default = "gp3"
}

variable "db_engine_version" {
  type    = string
  default = "16"
}

variable "db_name" {
  type    = string
  default = "oficina"
}

variable "db_username" {
  type    = string
  default = "oficina"
}
